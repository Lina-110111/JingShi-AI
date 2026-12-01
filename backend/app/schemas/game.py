"""游戏模块 Pydantic 模型，字段与 Android Retrofit DTO 对齐。"""

from datetime import datetime
from typing import Literal

from pydantic import BaseModel, Field, model_validator

from app.data.garbage_data import MODE_RULES

# 安卓每题答对得 10 分，服务端用这个上限做基本校验
MAX_SCORE_PER_QUESTION = 10

GameMode = Literal["EASY", "NORMAL", "HARD"]


class GarbageItemOut(BaseModel):
    """一道题。category 取值 0-3，image_key 由 Android 映射成 drawable。"""

    id: int
    name: str
    emoji: str
    category: int
    level: int
    image_key: str


class ApiBase(BaseModel):
    success: bool = True
    message: str = ""


class GarbageListData(BaseModel):
    total: int
    items: list[GarbageItemOut]


class GarbageListResponse(ApiBase):
    data: GarbageListData


class RoundData(BaseModel):
    mode: GameMode
    total_count: int
    items: list[GarbageItemOut]


class RoundResponse(ApiBase):
    data: RoundData


class SaveRecordRequest(BaseModel):
    mode: GameMode
    score: int = Field(ge=0, le=100000)
    correct_count: int = Field(ge=0)
    total_count: int = Field(ge=1)

    @model_validator(mode="after")
    def _check_consistency(self) -> "SaveRecordRequest":
        rule = MODE_RULES[self.mode]
        if self.total_count != rule["total_count"]:
            raise ValueError(f"{self.mode} 模式应为 {rule['total_count']} 题")
        if self.correct_count > self.total_count:
            raise ValueError("答对数不能超过总题数")
        if self.score > self.correct_count * MAX_SCORE_PER_QUESTION:
            raise ValueError("得分与答对数不匹配")
        return self


class GameRecordOut(BaseModel):
    id: int
    mode: str
    score: int
    correct_count: int
    total_count: int
    accuracy: float
    created_at: datetime


class SaveRecordResponse(ApiBase):
    data: GameRecordOut


class MyRecordsData(BaseModel):
    total: int
    best_score: int
    best_by_mode: dict[str, int]
    records: list[GameRecordOut]


class MyRecordsResponse(ApiBase):
    data: MyRecordsData
