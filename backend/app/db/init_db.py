"""建表脚本：python -m app.db.init_db（在 backend 目录下执行）。"""

import logging

from app.db.database import init_db

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")
logger = logging.getLogger("jingshi.db")


if __name__ == "__main__":
    try:
        init_db()
        logger.info("建表完成：users")
    except Exception:
        logger.exception("建表失败，请检查 MySQL 是否启动、.env 连接信息是否正确")
        raise SystemExit(1)
