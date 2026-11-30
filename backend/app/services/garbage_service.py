"""题库业务逻辑：以 MySQL 为准，表为空时回退到代码常量，保证接口永远有题。"""

import logging
import random

from sqlalchemy import select
from sqlalchemy.orm import Session

from app.data import garbage_data
from app.models.garbage_item import GarbageItem

logger = logging.getLogger("jingshi.garbage")


def sync_from_constants(db: Session) -> int:
    """把 garbage_data 里的题目按 id 幂等写入 MySQL，返回同步条数。

    重复执行不会产生重复数据：同 id 的行会被更新。
    """
    count = 0
    for raw in garbage_data.GARBAGE_ITEMS:
        db.merge(
            GarbageItem(
                id=raw["id"],
                name=raw["name"],
                emoji=raw["emoji"],
                category=raw["category"],
                level=raw["level"],
                image_key=raw["image_key"],
            )
        )
        count += 1
    db.commit()
    logger.info("题库同步完成，共 %s 题", count)
    return count


def list_items(
    db: Session, category: int | None = None, level: int | None = None
) -> list[GarbageItem]:
    """按分类/难度查题库；数据库为空时回退到代码常量，接口不会返回空列表。"""
    stmt = select(GarbageItem).order_by(GarbageItem.id)
    if category is not None:
        stmt = stmt.where(GarbageItem.category == category)
    if level is not None:
        stmt = stmt.where(GarbageItem.level == level)

    rows = list(db.scalars(stmt))
    if rows:
        return rows

    logger.warning("题库表为空，回退到代码常量")
    return [
        GarbageItem(
            id=raw["id"],
            name=raw["name"],
            emoji=raw["emoji"],
            category=raw["category"],
            level=raw["level"],
            image_key=raw["image_key"],
        )
        for raw in garbage_data.list_items(category, level)
    ]


def build_round(db: Session, mode: str) -> list[GarbageItem]:
    """按难度模式抽一局题：四类各抽 per_type 条，再整体打乱。"""
    rule = garbage_data.MODE_RULES[mode]
    all_items = list_items(db)

    selected: list[GarbageItem] = []
    for category in garbage_data.CATEGORY_NAMES:
        same_type = [item for item in all_items if item.category == category]
        candidates = [item for item in same_type if item.level <= rule["max_level"]]
        # 该难度下题目不够时回退到这一类全量，避免抽不满
        if len(candidates) < rule["per_type"]:
            candidates = same_type
        if not candidates:
            continue
        take = min(rule["per_type"], len(candidates))
        selected.extend(random.sample(candidates, take))

    random.shuffle(selected)
    return selected
