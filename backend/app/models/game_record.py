"""游戏成绩表（游戏模块，负责人：易鑫岚）。

只存一局的结果摘要，题目内容仍在题库里，不需要每题落库。
"""

from datetime import datetime

from sqlalchemy import BigInteger, DateTime, ForeignKey, Index, Integer, String, func
from sqlalchemy.orm import Mapped, mapped_column

from app.db.database import Base


class GameRecord(Base):
    __tablename__ = "game_records"
    __table_args__ = (
        # 查"我的记录"时按用户 + 时间倒序，走这个联合索引
        Index("ix_game_records_user_created", "user_id", "created_at"),
    )

    id: Mapped[int] = mapped_column(
        BigInteger().with_variant(Integer, "sqlite"), primary_key=True, autoincrement=True
    )
    user_id: Mapped[int] = mapped_column(
        BigInteger().with_variant(Integer, "sqlite"),
        ForeignKey("users.id", ondelete="CASCADE"),
        nullable=False,
        index=True,
    )
    # EASY / NORMAL / HARD，与 Android GarbageMode 枚举名一致
    mode: Mapped[str] = mapped_column(String(16), nullable=False)
    score: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    correct_count: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    total_count: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    created_at: Mapped[datetime] = mapped_column(
        DateTime, server_default=func.now(), nullable=False
    )

    def __repr__(self) -> str:
        return f"<GameRecord id={self.id} user_id={self.user_id} mode={self.mode} score={self.score}>"
