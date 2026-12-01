"""图片识别接口：POST /api/v1/recognition/predict。

模型在 main.py 的 lifespan 中通过 get_classifier() 加载一次，存放在 app.state，
本模块只复用该实例，不在请求中重复加载权重。
"""

import asyncio
import io
import logging

from fastapi import APIRouter, File, HTTPException, Request, UploadFile
from fastapi.concurrency import run_in_threadpool
from PIL import Image, UnidentifiedImageError

from app.schemas.response import PredictData, PredictResponse

logger = logging.getLogger("jingshi.recognize")

router = APIRouter(prefix="/api/v1/recognition", tags=["recognition"])

MAX_FILE_BYTES = 10 * 1024 * 1024
ALLOWED_CONTENT_TYPES = {"image/jpeg", "image/jpg", "image/png"}

# 推理是 CPU 密集的同步任务，限制为串行执行，避免多请求争抢 CPU
_inference_semaphore = asyncio.Semaphore(1)

SUGGESTIONS = {
    "可回收物": "清空瓶内液体、简单冲洗后投入可回收物收集容器",
    "有害垃圾": "请投入有害垃圾收集容器，勿与生活垃圾混投",
    "厨余垃圾": "沥干水分、去除包装后投入厨余垃圾收集容器",
    "其他垃圾": "投入其他垃圾收集容器",
}


@router.post("/predict", response_model=PredictResponse, summary="上传图片并识别垃圾类别")
async def predict_image(request: Request, file: UploadFile = File(...)):
    # 1. 媒体类型检查
    if file.content_type not in ALLOWED_CONTENT_TYPES:
        raise HTTPException(
            status_code=415,
            detail=f"不支持的图片格式: {file.content_type}，仅支持 JPG/JPEG/PNG",
        )

    # 2. 读取并检查大小（多读 1 字节用于判断是否超限）
    content = await file.read(MAX_FILE_BYTES + 1)
    if not content:
        raise HTTPException(status_code=400, detail="上传的图片为空")
    if len(content) > MAX_FILE_BYTES:
        raise HTTPException(status_code=413, detail="图片不能超过 10MB")

    # 3. 真正解码图片，不能只信扩展名
    try:
        image = Image.open(io.BytesIO(content))
        image = image.convert("RGB")
    except (UnidentifiedImageError, OSError, ValueError):
        logger.warning("图片解码失败: filename=%s, size=%s", file.filename, len(content))
        raise HTTPException(status_code=400, detail="图片内容无效或已损坏，无法解码")

    # 4. 模型可用性
    classifier = getattr(request.app.state, "classifier", None)
    if classifier is None:
        raise HTTPException(status_code=503, detail="模型未加载，暂时无法识别")

    # 5. 线程池推理（不阻塞事件循环），并用信号量限制并发
    try:
        async with _inference_semaphore:
            result = await run_in_threadpool(classifier.predict, image)
    except Exception:
        logger.exception("模型推理异常")
        raise HTTPException(status_code=500, detail="模型推理失败，请稍后重试")

    category = result["label"]
    data = PredictData(
        category=category,
        confidence=result["confidence"],
        probabilities=result["probs"],
        latency_ms=result["latency_ms"],
        suggestion=SUGGESTIONS.get(category, "请按当地垃圾分类规则投放"),
    )
    return PredictResponse(success=True, data=data, message="识别成功")
