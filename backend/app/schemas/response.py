"""接口响应数据结构。"""

from typing import Dict, Optional

from pydantic import BaseModel, Field


class PredictData(BaseModel):
    """单张图片的识别结果。"""

    category: str = Field(..., description="预测类别")
    confidence: float = Field(..., ge=0, le=1, description="预测类别置信度")
    probabilities: Dict[str, float] = Field(..., description="四类概率")
    latency_ms: float = Field(..., description="模型前向推理耗时（毫秒）")
    suggestion: str = Field(..., description="按类别给出的投放建议")


class PredictResponse(BaseModel):
    success: bool
    data: Optional[PredictData] = None
    message: str


class ErrorResponse(BaseModel):
    success: bool = False
    message: str
