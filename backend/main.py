import logging
import time
import uuid
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI, File, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from app.api.recognize import router as recognition_router
from app.services.classifier import get_classifier

from app.api.auth import router as auth_router
from app.api.game import router as game_router
from app.core.config import CORS_ORIGINS
from app.core.errors import install_error_handlers

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")
logger = logging.getLogger("jingshi")

MODEL_NAME = "resnet50_4class_final"


@asynccontextmanager
async def lifespan(app: FastAPI):
    """启动时加载一次模型，之后所有请求复用。"""
    t0 = time.perf_counter()
    try:
        app.state.classifier = get_classifier()
        app.state.model_error = None
        logger.info("模型加载成功: %s，耗时 %.1f ms", MODEL_NAME, (time.perf_counter() - t0) * 1000)
    except Exception as exc:
        app.state.classifier = None
        app.state.model_error = f"{type(exc).__name__}: {exc}"
        logger.exception("模型加载失败，识别接口将返回 503")
    yield
    app.state.classifier = None


app = FastAPI(
    title="净识AI后端服务",
    description="AI垃圾分类识别系统后端接口",
    version="1.0.0",
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    # 开发阶段默认放开，生产环境请在 .env 里用 CORS_ORIGINS 收紧到具体域名
    allow_origins=CORS_ORIGINS,
    allow_credentials=False,
    allow_methods=["*"],
    allow_headers=["*"],
)

install_error_handlers(app)

app.include_router(recognition_router)
app.include_router(auth_router)
app.include_router(game_router)

UPLOAD_DIR = Path("uploads")
UPLOAD_DIR.mkdir(exist_ok=True)


@app.get("/")
async def root():
    return {
        "message": "欢迎使用净识AI后端服务！",
        "status": "running",
        "port": 8084,
    }


@app.get("/health")
async def health():
    loaded = getattr(app.state, "classifier", None) is not None
    payload = {
        "status": "ok" if loaded else "unavailable",
        "model_loaded": loaded,
        "model_name": MODEL_NAME,
    }
    if not loaded:
        payload["error"] = getattr(app.state, "model_error", None) or "模型未加载"
        return JSONResponse(status_code=503, content=payload)
    return payload


@app.post("/api/v1/recognition/upload")
async def upload_image(file: UploadFile = File(...)):
    """旧版上传接口，保留兼容；识别请用 /api/v1/recognition/predict。"""

    allowed_types = ["image/jpeg", "image/png", "image/webp"]

    if file.content_type not in allowed_types:
        return {
            "success": False,
            "message": "暂不支持该图片格式",
        }

    suffix = Path(file.filename or "").suffix.lower()

    if suffix not in [".jpg", ".jpeg", ".png", ".webp"]:
        suffix = ".jpg" if file.content_type == "image/jpeg" else (
            ".png" if file.content_type == "image/png" else ".webp"
        )

    filename = f"{uuid.uuid4().hex}{suffix}"
    file_path = UPLOAD_DIR / filename

    content = await file.read()

    if not content:
        return {
            "success": False,
            "message": "上传的图片为空",
        }

    if len(content) > 10 * 1024 * 1024:
        return {
            "success": False,
            "message": "图片不能超过10MB",
        }

    with open(file_path, "wb") as f:
        f.write(content)

    return {
        "success": True,
        "message": "图片上传成功",
        "filename": filename,
        "model_status": "loaded" if getattr(app.state, "classifier", None) else "unavailable",
    }
