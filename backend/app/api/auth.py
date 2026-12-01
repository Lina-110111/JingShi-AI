"""用户认证路由：注册 / 登录 / 当前用户。"""

import logging

from fastapi import APIRouter, Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.orm import Session

from app.core.security import decode_access_token
from app.db.database import get_db
from app.schemas.auth import (
    LoginRequest,
    LoginResponse,
    MeResponse,
    RegisterRequest,
    RegisterResponse,
    UserInfo,
)
from app.services import auth_service

logger = logging.getLogger("jingshi.auth")

router = APIRouter(prefix="/api/v1/auth", tags=["auth"])
bearer_scheme = HTTPBearer(auto_error=False)


def _to_user_info(user) -> UserInfo:
    return UserInfo(user_id=user.id, username=user.username, nickname=user.nickname)


def _credentials_error() -> HTTPException:
    return HTTPException(
        status_code=status.HTTP_401_UNAUTHORIZED,
        detail="身份认证失败，请重新登录",
        headers={"WWW-Authenticate": "Bearer"},
    )


def get_current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer_scheme),
    db: Session = Depends(get_db),
):
    """从 Bearer Token 解析用户 id，再回库取真实用户。"""
    if credentials is None or not credentials.credentials:
        raise _credentials_error()

    user_id = decode_access_token(credentials.credentials)
    if user_id is None:
        raise _credentials_error()

    user = auth_service.get_user_by_id(db, user_id)
    if user is None:
        raise _credentials_error()
    return user


@router.post("/register", response_model=RegisterResponse, summary="用户注册")
def register(payload: RegisterRequest, db: Session = Depends(get_db)) -> RegisterResponse:
    try:
        user = auth_service.register_user(db, payload.username, payload.password)
    except auth_service.UsernameAlreadyExists:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT, detail="用户名已存在"
        ) from None

    return RegisterResponse(
        success=True, data=_to_user_info(user), message="注册成功"
    )


@router.post("/login", response_model=LoginResponse, summary="用户登录")
def login(payload: LoginRequest, db: Session = Depends(get_db)) -> LoginResponse:
    user = auth_service.authenticate_user(db, payload.username, payload.password)
    if user is None:
        # 统一提示，不暴露"用户不存在"还是"密码错了"
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED, detail="用户名或密码错误"
        )

    token = auth_service.issue_token(user)
    return LoginResponse(
        success=True,
        data={
            **_to_user_info(user).model_dump(),
            "access_token": token,
            "token_type": "bearer",
        },
        message="登录成功",
    )


@router.get("/me", response_model=MeResponse, summary="获取当前登录用户")
def me(current_user=Depends(get_current_user)) -> MeResponse:
    return MeResponse(
        success=True, data=_to_user_info(current_user), message="获取用户信息成功"
    )
