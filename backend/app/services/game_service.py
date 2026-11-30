"""游戏成绩业务逻辑（游戏模块，负责人：易鑫岚）。"""

from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.models.game_record import GameRecord


def save_record(
    db: Session,
    user_id: int,
    mode: str,
    score: int,
    correct_count: int,
    total_count: int,
) -> GameRecord:
    """落一条成绩。user_id 只能来自 Token，不接受客户端传。"""
    record = GameRecord(
        user_id=user_id,
        mode=mode,
        score=score,
        correct_count=correct_count,
        total_count=total_count,
    )
    db.add(record)
    db.commit()
    db.refresh(record)
    return record


def list_user_records(
    db: Session, user_id: int, limit: int, offset: int
) -> tuple[int, int, dict[str, int], list[GameRecord]]:
    """返回 (总条数, 历史最高分, 各模式最高分, 当前页记录)。"""
    total = (
        db.scalar(
            select(func.count()).select_from(GameRecord).where(GameRecord.user_id == user_id)
        )
        or 0
    )

    records = list(
        db.scalars(
            select(GameRecord)
            .where(GameRecord.user_id == user_id)
            # 同一秒内的多局按 id 倒序兜底，保证顺序稳定
            .order_by(GameRecord.created_at.desc(), GameRecord.id.desc())
            .limit(limit)
            .offset(offset)
        )
    )

    best_score = (
        db.scalar(select(func.max(GameRecord.score)).where(GameRecord.user_id == user_id)) or 0
    )

    rows = db.execute(
        select(GameRecord.mode, func.max(GameRecord.score))
        .where(GameRecord.user_id == user_id)
        .group_by(GameRecord.mode)
    ).all()
    best_by_mode = {mode: int(score or 0) for mode, score in rows}

    return int(total), int(best_score), best_by_mode, records
