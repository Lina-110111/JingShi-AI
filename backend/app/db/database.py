"""SQLAlchemy 2.x 数据库连接：引擎、会话工厂、Base、会话依赖。"""

import logging

from sqlalchemy import create_engine
from sqlalchemy.orm import DeclarativeBase, sessionmaker

from app.core.config import DATABASE_URL

logger = logging.getLogger("jingshi.db")

_is_sqlite = DATABASE_URL.startswith("sqlite")

_engine_kwargs = {"pool_pre_ping": True, "future": True}
if _is_sqlite:
    # 本地自测场景：单文件 SQLite，允许多线程访问
    _engine_kwargs = {"future": True, "connect_args": {"check_same_thread": False}}
else:
    _engine_kwargs.update({"pool_recycle": 3600, "pool_size": 5, "max_overflow": 10})

try:
    engine = create_engine(DATABASE_URL, **_engine_kwargs)
    logger.info("数据库引擎已创建: %s", "sqlite" if _is_sqlite else "mysql")
except Exception:
    logger.exception("数据库引擎创建失败，请检查 .env 中的连接配置")
    raise

SessionLocal = sessionmaker(bind=engine, autoflush=False, autocommit=False, expire_on_commit=False)


class Base(DeclarativeBase):
    """所有 ORM 模型的基类。"""


def get_db():
    """FastAPI 依赖：每个请求一个会话，用完自动关闭。"""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()


def init_db() -> None:
    """建表（仅开发阶段用；生产应改用迁移脚本）。"""
    # 必须先 import 模型，表才会注册到 Base.metadata
    from app import models  # noqa: F401

    Base.metadata.create_all(bind=engine)
    _sync_garbage_seed()


def _sync_garbage_seed() -> None:
    """题库是静态数据，建表后同步一次；按 id 覆盖，不会重复插入。"""
    from app.services.garbage_service import sync_from_constants

    with SessionLocal() as db:
        sync_from_constants(db)
