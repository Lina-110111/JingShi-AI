"""应用配置：统一从 .env 读取，禁止在代码里硬编码密码和密钥。"""

import os
from pathlib import Path
from urllib.parse import quote_plus

from dotenv import load_dotenv

# backend/ 目录，.env 就放在这里
BASE_DIR = Path(__file__).resolve().parent.parent.parent
load_dotenv(BASE_DIR / ".env")

# ---------- MySQL ----------
DB_HOST = os.getenv("DB_HOST", "127.0.0.1")
DB_PORT = os.getenv("DB_PORT", "3306")
DB_NAME = os.getenv("DB_NAME", "jingshi_ai")
DB_USER = os.getenv("DB_USER", "root")
DB_PASSWORD = quote_plus(os.getenv("DB_PASSWORD", ""))

_default_mysql_url = (
    f"mysql+pymysql://{DB_USER}:{DB_PASSWORD}@{DB_HOST}:{DB_PORT}/{DB_NAME}"
    "?charset=utf8mb4"
)

# 允许直接用完整连接串覆盖（本地自测时可指向 sqlite，例如 sqlite:///./dev.db）
DATABASE_URL = os.getenv("DATABASE_URL", _default_mysql_url)

# ---------- JWT ----------
JWT_SECRET_KEY = os.getenv("JWT_SECRET_KEY", "dev-only-insecure-secret-please-change")
JWT_ALGORITHM = os.getenv("JWT_ALGORITHM", "HS256")
ACCESS_TOKEN_EXPIRE_MINUTES = int(os.getenv("ACCESS_TOKEN_EXPIRE_MINUTES", "10080"))

# ---------- CORS ----------
# 默认放开，生产环境用 CORS_ORIGINS 指定具体来源，逗号分隔
CORS_ORIGINS = [
    origin.strip()
    for origin in os.getenv("CORS_ORIGINS", "*").split(",")
    if origin.strip()
]

# ---------- 业务规则 ----------
USERNAME_MIN_LENGTH = 3
USERNAME_MAX_LENGTH = 32
PASSWORD_MIN_LENGTH = 6
PASSWORD_MAX_LENGTH = 64
DEFAULT_NICKNAME = "净识用户"
