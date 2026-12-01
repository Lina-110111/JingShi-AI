"""认证相关 Pydantic 模型，字段与 Android Retrofit DTO 保持一致。"""

from pydantic import BaseModel, ConfigDict, Field

from app.core.config import (
    PASSWORD_MAX_LENGTH,
    PASSWORD_MIN_LENGTH,
    USERNAME_MAX_LENGTH,
    USERNAME_MIN_LENGTH,
)


class RegisterRequest(BaseModel):
    username: str = Field(
        min_length=USERNAME_MIN_LENGTH,
        max_length=USERNAME_MAX_LENGTH,
        pattern=r"^[A-Za-z0-9_]+$",
        description="3-32 位，仅字母数字下划线",
    )
    password: str = Field(
        min_length=PASSWORD_MIN_LENGTH,
        max_length=PASSWORD_MAX_LENGTH,
        description="6-64 位",
    )


class LoginRequest(BaseModel):
    username: str = Field(min_length=1, max_length=USERNAME_MAX_LENGTH)
    password: str = Field(min_length=1, max_length=PASSWORD_MAX_LENGTH)


class UserInfo(BaseModel):
    """用户基础信息，任何响应都不包含 password_hash。"""

    model_config = ConfigDict(from_attributes=True)

    user_id: int
    username: str
    nickname: str


class LoginInfo(UserInfo):
    access_token: str
    token_type: str = "bearer"


class ApiResponse(BaseModel):
    success: bool
    message: str


class RegisterResponse(ApiResponse):
    data: UserInfo


class LoginResponse(ApiResponse):
    data: LoginInfo


class MeResponse(ApiResponse):
    data: UserInfo
