"""密码哈希与 JWT 签发/校验工具。"""

import hashlib
import logging
from datetime import datetime, timedelta, timezone

import bcrypt
from jose import JWTError, jwt

from app.core.config import ACCESS_TOKEN_EXPIRE_MINUTES, JWT_ALGORITHM, JWT_SECRET_KEY

logger = logging.getLogger("jingshi.security")


# ---------- 密码 ----------
def _digest(password: str) -> bytes:
    """先做 SHA-256 摘要把长度固定成 32 字节。

    原因：bcrypt 5.x 对超过 72 字节的密码直接抛 ValueError，
    而业务允许 64 个字符，中文密码很容易超过 72 字节。
    预摘要之后长度恒定，既不会截断也不会报错。
    """
    return hashlib.sha256(password.encode("utf-8")).digest()


def hash_password(password: str) -> str:
    """bcrypt 哈希，返回可直接入库的字符串。"""
    return bcrypt.hashpw(_digest(password), bcrypt.gensalt()).decode("utf-8")


def verify_password(password: str, password_hash: str) -> bool:
    """校验明文与哈希是否匹配，任何异常都当作不匹配。"""
    try:
        return bcrypt.checkpw(_digest(password), password_hash.encode("utf-8"))
    except (ValueError, TypeError):
        return False


# ---------- JWT ----------
def create_access_token(user_id: int) -> str:
    """签发 access token，sub 固定为服务端查出来的用户 id。"""
    expire = datetime.now(timezone.utc) + timedelta(minutes=ACCESS_TOKEN_EXPIRE_MINUTES)
    payload = {"sub": str(user_id), "exp": expire, "iat": datetime.now(timezone.utc)}
    return jwt.encode(payload, JWT_SECRET_KEY, algorithm=JWT_ALGORITHM)


def decode_access_token(token: str) -> int | None:
    """校验签名与过期时间，成功返回用户 id，失败返回 None。"""
    try:
        payload = jwt.decode(token, JWT_SECRET_KEY, algorithms=[JWT_ALGORITHM])
        sub = payload.get("sub")
        if sub is None:
            return None
        return int(sub)
    except (JWTError, ValueError, TypeError):
        # 不打印 token 内容，只记一条失败日志
        logger.warning("JWT 校验失败")
        return None
