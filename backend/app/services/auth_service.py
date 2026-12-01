"""认证业务逻辑：注册、登录、按 id 取用户。"""

import logging

from sqlalchemy import select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.core.config import DEFAULT_NICKNAME
from app.core.security import create_access_token, hash_password, verify_password
from app.models.user import User

logger = logging.getLogger("jingshi.auth")


class UsernameAlreadyExists(Exception):
    """用户名已被占用，路由层转 409。"""


def get_user_by_username(db: Session, username: str) -> User | None:
    return db.scalar(select(User).where(User.username == username))


def get_user_by_id(db: Session, user_id: int) -> User | None:
    return db.get(User, user_id)


def register_user(db: Session, username: str, password: str) -> User:
    """注册：密码哈希后入库，用户名冲突抛 UsernameAlreadyExists。"""
    if get_user_by_username(db, username) is not None:
        raise UsernameAlreadyExists(username)

    user = User(
        username=username,
        password_hash=hash_password(password),
        nickname=DEFAULT_NICKNAME,
    )
    db.add(user)
    try:
        db.commit()
    except IntegrityError:
        # 并发注册同一用户名时兜底，唯一索引会拦下
        db.rollback()
        raise UsernameAlreadyExists(username)
    db.refresh(user)
    logger.info("新用户注册成功: id=%s", user.id)
    return user


def authenticate_user(db: Session, username: str, password: str) -> User | None:
    """校验用户名+密码，成功返回 User，失败返回 None（不区分用户是否存在）。"""
    user = get_user_by_username(db, username)
    if user is None:
        # 即使查不到用户也跑一次哈希，避免响应时间泄露账号是否存在
        verify_password(password, hash_password("dummy-password"))
        return None
    if not verify_password(password, user.password_hash):
        return None
    return user


def issue_token(user: User) -> str:
    return create_access_token(user.id)
