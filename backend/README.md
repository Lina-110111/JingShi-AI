# JingShi-AI Backend

净识AI 后端服务：FastAPI + ResNet50 四分类垃圾分类识别（CPU 推理）。

## 环境要求

- Python **3.11**（已验证 3.11.4）
- 内存 ≥ 2GB，纯 CPU 即可，不需要 GPU
- Windows / macOS / Linux 均可

## 快速开始

```powershell
cd backend

# 1. 创建虚拟环境
python -m venv .venv
.\.venv\Scripts\Activate.ps1          # macOS/Linux: source .venv/bin/activate

# 2. 安装依赖
python -m pip install -U pip
pip install -r requirements.txt

# 如果 torch 下载慢或误装成 CUDA 版本，可改用 CPU 源单独安装：
# pip install torch==2.15.0 torchvision==0.29.2 --index-url https://download.pytorch.org/whl/cpu
```

## 模型权重准备

权重文件较大（90MB），**不纳入 Git**（`.gitignore` 已忽略 `*.pth`）。

| 项目 | 值 |
| :--- | :--- |
| 路径 | `weights/resnet50_4class_final.pth` |
| 大小 | 94,382,017 字节（90.0 MiB） |
| SHA-256 | `27CE7F331DDF564569281C9A57B8E939F5F04232E600A2451985F13D030B1299` |
| 类别顺序 | 可回收物 / 有害垃圾 / 厨余垃圾 / 其他垃圾 |

新机器上二选一：

```powershell
# 方式 A：从模型训练项目复制
Copy-Item D:\study\Android\model-test\waste-classifier\weights\resnet50_4class_final.pth .\weights\

# 方式 B：从团队网盘/Release 下载后放入 weights\ 目录
```

复制后核对完整性：

```powershell
Get-FileHash .\weights\resnet50_4class_final.pth -Algorithm SHA256
```

权重缺失时服务仍能启动，只是 `/health` 返回 503、识别接口不可用。

## 启动服务

```powershell
.\.venv\Scripts\python.exe -m uvicorn main:app --host 0.0.0.0 --port 8084
```

- 启动时通过 FastAPI lifespan 加载一次模型（约 0.8–6 秒，取决于磁盘），之后所有请求复用
- 启动日志出现 `模型加载成功` 即为正常
- 接口文档：http://127.0.0.1:8084/docs

## 接口说明

### GET /health

正常（200）：

```json
{"status": "ok", "model_loaded": true, "model_name": "resnet50_4class_final"}
```

模型不可用（503）：

```json
{"status": "unavailable", "model_loaded": false, "model_name": "resnet50_4class_final", "error": "..."}
```

### POST /api/v1/recognition/predict

- 请求：`multipart/form-data`，文件字段名固定为 `file`
- 支持 JPG / JPEG / PNG，最大 10MB
- 图片只在内存中处理，不写入 `uploads/`

```powershell
curl.exe -X POST -F "file=@D:\photo.jpg;type=image/jpeg" `
  http://127.0.0.1:8084/api/v1/recognition/predict
```

成功响应（200）：

```json
{
  "success": true,
  "data": {
    "category": "可回收物",
    "confidence": 0.9529,
    "probabilities": {"可回收物": 0.9529, "有害垃圾": 0.0064, "厨余垃圾": 0.0001, "其他垃圾": 0.0405},
    "latency_ms": 58.46,
    "suggestion": "清空瓶内液体、简单冲洗后投入可回收物收集容器"
  },
  "message": "识别成功"
}
```

错误码：

| 状态码 | 场景 |
| :--- | :--- |
| 400 | 空文件，或图片内容损坏/无法解码 |
| 413 | 文件超过 10MB |
| 415 | 非 JPG/JPEG/PNG 媒体类型 |
| 503 | 模型未加载 |
| 500 | 推理过程异常 |

`latency_ms` 只统计模型前向耗时（不含读文件与解码），CPU 单张约 35–60ms。

### POST /api/v1/recognition/upload（旧版兼容）

仅保存图片到 `uploads/`，不做识别，保留给旧客户端；新功能请用 `/predict`。

## 目录结构

```
backend/
├─ app/
│  ├─ api/recognize.py        # 识别路由
│  ├─ models/waste_classifier.py
│  ├─ schemas/response.py
│  └─ services/classifier.py  # 权重加载 + 预处理 + 推理
├─ weights/resnet50_4class_final.pth
├─ uploads/                   # 旧上传接口的临时文件（不进 Git）
├─ main.py                    # FastAPI 入口 + lifespan + /health
└─ requirements.txt
```

## 已知限制

- 模型按“画面中只有一件垃圾”训练，多物体混放时不保证正确
- 单张真实照片准确率约 80%（锁定测试集 391 张），杂乱背景下可能下浮
- 推理并发被限制为 1（CPU 资源保护），吞吐约 15–20 张/秒
- 未做鉴权与限流，CORS 全开放，仅适合课程演示
