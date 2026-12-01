"""全局异常处理：数据库不可用时返回 503，而不是把 500 堆栈丢给客户端。"""

import logging

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse
from sqlalchemy.exc import SQLAlchemyError

logger = logging.getLogger("jingshi.error")


def install_error_handlers(app: FastAPI) -> None:
    """在 app 上注册数据库异常处理。main.py 和临时自测入口都要调用。"""

    @app.exception_handler(SQLAlchemyError)
    async def _handle_db_error(request: Request, exc: SQLAlchemyError) -> JSONResponse:
        # 只记录错误类型和路径，不打印完整异常栈里可能出现的连接串
        logger.error(
            "数据库操作失败 %s %s -> %s", request.method, request.url.path, type(exc).__name__
        )
        return JSONResponse(
            status_code=503,
            content={
                "success": False,
                "data": None,
                "message": "数据库暂时不可用，请稍后重试",
            },
        )
