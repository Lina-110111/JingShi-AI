"""净识AI 四分类模型结构定义（与训练导出的权重严格一致）。

训练侧结构：torchvision ResNet50（ImageNet-1K V2 预训练骨干）+ 4 类线性头。
权重要求：state_dict 直接 load，因此这里不能改动层名或维度。
"""

import torch.nn as nn
from torchvision import models

# 类别顺序必须与训练/导出时一致，不能调整
CLASS_NAMES = ["可回收物", "有害垃圾", "厨余垃圾", "其他垃圾"]
NUM_CLASSES = len(CLASS_NAMES)

INPUT_SIZE = 224
RESNET_FEATURE_DIM = 2048


def build_waste_classifier(pretrained: bool = False) -> nn.Module:
    """构建四分类模型。

    pretrained=True 仅用于全新训练；加载已有 .pth 时必须保持 False，
    避免多余的网络下载，权重会被 load_state_dict 覆盖。
    """
    weights = models.ResNet50_Weights.IMAGENET1K_V2 if pretrained else None
    model = models.resnet50(weights=weights)
    model.fc = nn.Linear(RESNET_FEATURE_DIM, NUM_CLASSES)
    return model
