"""游戏模块路由（负责人：易鑫岚）：题库下发 + 成绩上传/查询。

与识别模块互不干涉，只新增 /api/v1/garbage/* 和 /api/v1/game/* 两组路由，
不改动队友的 /api/v1/recognition/* 与 /health。
"""

import logging

from fastapi import APIRouter, Depends, HTTPException, Query, status
from sqlalchemy.orm import Session

from app.api.auth import get_current_user
from app.db.database import get_db
from app.schemas.game import (
    GarbageItemOut,
    GarbageListData,
    GarbageListResponse,
    GameMode,
    GameRecordOut,
    MyRecordsData,
    MyRecordsResponse,
    RoundData,
    RoundResponse,
    SaveRecordRequest,
    SaveRecordResponse,
)
from app.services import game_service, garbage_service

logger = logging.getLogger("jingshi.game")

router = APIRouter(tags=["game"])


def _to_out(record) -> GameRecordOut:
    accuracy = (
        round(record.correct_count / record.total_count * 100, 1) if record.total_count else 0.0
    )
    return GameRecordOut(
        id=record.id,
        mode=record.mode,
        score=record.score,
        correct_count=record.correct_count,
        total_count=record.total_count,
        accuracy=accuracy,
        created_at=record.created_at,
    )


def _to_garbage(item) -> GarbageItemOut:
    return GarbageItemOut(
        id=item.id,
        name=item.name,
        emoji=item.emoji,
        category=item.category,
        level=item.level,
        image_key=item.image_key,
    )


# ---------- 题库 ----------
@router.get("/api/v1/garbage/list", response_model=GarbageListResponse, summary="获取题库")
def list_garbage(
    category: int | None = Query(None, ge=0, le=3, description="0 可回收/1 厨余/2 有害/3 其他"),
    level: int | None = Query(None, ge=1, le=3, description="1 基础/2 中等/3 困难"),
    db: Session = Depends(get_db),
) -> GarbageListResponse:
    items = garbage_service.list_items(db, category, level)
    return GarbageListResponse(
        success=True,
        data=GarbageListData(total=len(items), items=[_to_garbage(item) for item in items]),
        message="获取题库成功",
    )


@router.get("/api/v1/garbage/round", response_model=RoundResponse, summary="按难度随机抽一局题")
def garbage_round(
    mode: GameMode = Query("EASY", description="EASY / NORMAL / HARD"),
    db: Session = Depends(get_db),
) -> RoundResponse:
    items = garbage_service.build_round(db, mode)
    return RoundResponse(
        success=True,
        data=RoundData(mode=mode, total_count=len(items), items=[_to_garbage(item) for item in items]),
        message="抽题成功",
    )


# ---------- 成绩 ----------
@router.post(
    "/api/v1/game/records",
    response_model=SaveRecordResponse,
    status_code=status.HTTP_201_CREATED,
    summary="上传一局游戏成绩",
)
def save_record(
    payload: SaveRecordRequest,
    current_user=Depends(get_current_user),
    db: Session = Depends(get_db),
) -> SaveRecordResponse:
    record = game_service.save_record(
        db,
        user_id=current_user.id,
        mode=payload.mode,
        score=payload.score,
        correct_count=payload.correct_count,
        total_count=payload.total_count,
    )
    return SaveRecordResponse(success=True, data=_to_out(record), message="成绩保存成功")


@router.get(
    "/api/v1/game/records/me",
    response_model=MyRecordsResponse,
    summary="我的游戏记录",
)
def my_records(
    limit: int = Query(20, ge=1, le=100),
    offset: int = Query(0, ge=0),
    current_user=Depends(get_current_user),
    db: Session = Depends(get_db),
) -> MyRecordsResponse:
    total, best_score, best_by_mode, records = game_service.list_user_records(
        db, user_id=current_user.id, limit=limit, offset=offset
    )
    return MyRecordsResponse(
        success=True,
        data=MyRecordsData(
            total=total,
            best_score=best_score,
            best_by_mode=best_by_mode,
            records=[_to_out(record) for record in records],
        ),
        message="获取游戏记录成功",
    )
