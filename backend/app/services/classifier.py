"""模型加载与推理服务。

使用方式（在 backend 目录下）：
    .\\.venv\\Scripts\\python.exe -m app.services.classifier --image D:\\some\\photo.jpg

预处理与训练时完全一致：
    Resize((224, 224)) -> ToTensor() -> Normalize(ImageNet mean/std)
"""

import argparse
import time
from pathlib import Path
from typing import Dict, List, Union

import torch
from PIL import Image
from torchvision import transforms

from app.models.waste_classifier import (
    CLASS_NAMES,
    INPUT_SIZE,
    build_waste_classifier,
)

# backend/weights/resnet50_4class_final.pth
DEFAULT_MODEL_PATH = Path(__file__).resolve().parents[2] / "weights" / "resnet50_4class_final.pth"

# 与训练脚本 finetune/predict.py 保持完全一致
PREPROCESS = transforms.Compose([
    transforms.Resize((INPUT_SIZE, INPUT_SIZE)),
    transforms.ToTensor(),
    transforms.Normalize([0.485, 0.456, 0.406], [0.229, 0.224, 0.225]),
])

_CACHE: Dict[str, "WasteClassifier"] = {}


class WasteClassifier:
    """ResNet50 四分类模型封装：加载权重 + 预处理 + 推理。"""

    def __init__(self, model_path: Union[str, Path] = DEFAULT_MODEL_PATH, device: str = "cpu"):
        model_path = Path(model_path)
        if not model_path.exists():
            raise FileNotFoundError(f"模型权重不存在: {model_path}")

        self.device = torch.device(device)
        self.model_path = model_path
        self.model = build_waste_classifier(pretrained=False)
        state_dict = torch.load(model_path, map_location=self.device)
        self.model.load_state_dict(state_dict)
        self.model.to(self.device).eval()

        # 预热一次，避免首次推理把初始化耗时算进指标
        with torch.no_grad():
            self.model(torch.zeros(1, 3, INPUT_SIZE, INPUT_SIZE, device=self.device))

    def predict(self, image: Union[str, Path, Image.Image], top_k: int = 4) -> Dict:
        """对单张图片做四分类。

        返回: label / confidence / probs / latency_ms
        latency_ms 只统计模型前向耗时（不含图片读取与预处理）。
        """
        if isinstance(image, (str, Path)):
            image = Image.open(image)
        image = image.convert("RGB")

        tensor = PREPROCESS(image).unsqueeze(0).to(self.device)
        t0 = time.perf_counter()
        with torch.no_grad():
            logits = self.model(tensor)
        latency_ms = (time.perf_counter() - t0) * 1000

        probs: List[float] = torch.softmax(logits, dim=1)[0].cpu().tolist()
        order = sorted(range(len(probs)), key=lambda i: -probs[i])[:top_k]

        return {
            "label": CLASS_NAMES[order[0]],
            "confidence": round(probs[order[0]], 4),
            "probs": {CLASS_NAMES[i]: round(probs[i], 4) for i in range(len(probs))},
            "top_k": [(CLASS_NAMES[i], round(probs[i], 4)) for i in order],
            "latency_ms": round(latency_ms, 2),
        }


def get_classifier(model_path: Union[str, Path] = DEFAULT_MODEL_PATH,
                   device: str = "cpu") -> WasteClassifier:
    """进程级单例，避免每个请求重复加载 90MB 权重。"""
    key = f"{Path(model_path).resolve()}|{device}"
    if key not in _CACHE:
        _CACHE[key] = WasteClassifier(model_path, device)
    return _CACHE[key]


def main():
    parser = argparse.ArgumentParser(description="净识AI 四分类模型命令行推理")
    parser.add_argument("--image", required=True, help="图片路径")
    parser.add_argument("--model", default=str(DEFAULT_MODEL_PATH))
    parser.add_argument("--repeat", type=int, default=10, help="重复推理次数，用于测 CPU 耗时")
    args = parser.parse_args()

    t0 = time.perf_counter()
    clf = get_classifier(args.model)
    load_ms = (time.perf_counter() - t0) * 1000

    result = clf.predict(args.image)

    # 重复推理，取中位数/均值
    latencies = []
    for _ in range(max(1, args.repeat)):
        latencies.append(clf.predict(args.image)["latency_ms"])
    latencies.sort()
    median = latencies[len(latencies) // 2]
    mean = sum(latencies) / len(latencies)

    print(f"模型: {args.model}")
    print(f"图片: {args.image}")
    print(f"加载+预热耗时: {load_ms:.1f} ms")
    print(f"预测结果: {result['label']}  置信度={result['confidence'] * 100:.2f}%")
    print("各类概率: " + ", ".join(f"{k}={v * 100:.2f}%" for k, v in result["probs"].items()))
    print(f"CPU 前向耗时: 中位数 {median:.1f} ms / 均值 {mean:.1f} ms (repeat={len(latencies)})")


if __name__ == "__main__":
    main()
