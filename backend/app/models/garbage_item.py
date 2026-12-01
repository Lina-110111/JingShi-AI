"""题库表（游戏模块，负责人：易鑫岚）。

题目内容本身是静态数据，这张表的作用是让题库归后端和 MySQL 管，
不再散落在 Android 代码里。
"""

from datetime import datetime

from sqlalchemy import DateTime, Integer, String, func
from sqlalchemy.orm import Mapped, mapped_column

from app.db.database import Base


class GarbageItem(Base):
    __tablename__ = "garbage_items"

    # 直接用题库里的 id（1-40），同步时按 id 幂等 upsert
    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=False)
    name: Mapped[str] = mapped_column(String(64), nullable=False)
    emoji: Mapped[str] = mapped_column(String(16), nullable=False, default="")
    # 0 可回收物 / 1 厨余垃圾 / 2 有害垃圾 / 3 其他垃圾
    category: Mapped[int] = mapped_column(Integer, nullable=False, index=True)
    # 1 基础 / 2 中等 / 3 困难
    level: Mapped[int] = mapped_column(Integer, nullable=False, default=1, index=True)
    image_key: Mapped[str] = mapped_column(String(64), nullable=False, default="")
    created_at: Mapped[datetime] = mapped_column(
        DateTime, server_default=func.now(), nullable=False
    )

    def __repr__(self) -> str:
        return f"<GarbageItem id={self.id} name={self.name} category={self.category}>"
