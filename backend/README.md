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

## 用户认证模块（MySQL + JWT）

### 1. 建库

```sql
CREATE DATABASE IF NOT EXISTS jingshi_ai
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

### 2. 配置环境变量

复制 `.env.example` 为 `.env`，按实际情况填写。**`.env` 已在 `.gitignore` 中，禁止提交密码和密钥。**

| 变量 | 说明 | 示例 |
| :--- | :--- | :--- |
| `DB_HOST` | MySQL 地址 | `127.0.0.1` |
| `DB_PORT` | 端口 | `3306` |
| `DB_NAME` | 数据库名 | `jingshi_ai` |
| `DB_USER` | 用户名 | `root` |
| `DB_PASSWORD` | 密码 | 自己填，不要写进代码 |
| `JWT_SECRET_KEY` | 签名密钥 | 随机字符串 |
| `JWT_ALGORITHM` | 算法 | `HS256` |
| `ACCESS_TOKEN_EXPIRE_MINUTES` | Token 有效期（分钟） | `10080`（7 天） |
| `CORS_ORIGINS` | 允许的来源，逗号分隔 | 开发期 `*` |

生成 JWT 密钥：

```powershell
python -c "import secrets; print(secrets.token_urlsafe(48))"
```

### 3. 安装依赖

```powershell
cd backend
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

认证模块新增依赖：`sqlalchemy>=2.0`、`pymysql`、`python-dotenv`、`bcrypt`、`python-jose[cryptography]`。

### 4. 建表

```powershell
python -m app.db.init_db
```

会创建 `users` 表（`bigint` 自增主键、`username` 唯一索引、`password_hash`、`nickname`、`avatar`、`created_at`、`updated_at`）。

### 5. 启动

```powershell
.\.venv\Scripts\python.exe -m uvicorn main:app --host 0.0.0.0 --port 8084
```

接口文档：http://127.0.0.1:8084/docs

### 6. 认证接口

#### POST /api/v1/auth/register

```json
{"username": "test001", "password": "password123"}
```

成功（200）：

```json
{
  "success": true,
  "data": {"user_id": 1, "username": "test001", "nickname": "净识用户"},
  "message": "注册成功"
}
```

用户名已存在返回 409，参数不合法（用户名 3–32 位字母数字下划线、密码 6–64 位）返回 422。

#### POST /api/v1/auth/login

```json
{"username": "test001", "password": "password123"}
```

成功（200）：

```json
{
  "success": true,
  "data": {
    "user_id": 1,
    "username": "test001",
    "nickname": "净识用户",
    "access_token": "真实JWT",
    "token_type": "bearer"
  },
  "message": "登录成功"
}
```

用户名或密码错误统一返回 401，不区分账号是否存在。

#### GET /api/v1/auth/me

请求头：`Authorization: Bearer <access_token>`

成功（200）：

```json
{
  "success": true,
  "data": {"user_id": 1, "username": "test001", "nickname": "净识用户"},
  "message": "获取用户信息成功"
}
```

无 Token、Token 无效或已过期均返回 401。用户身份只从 Token 的 `sub` 解析，不接受请求参数指定 `user_id`。

### 7. 安全说明

- 密码只存 bcrypt 哈希（`$2b$` 前缀），库中无明文。
- Token 有效期默认 7 天，签名密钥从 `.env` 读取。
- 所有查询走 SQLAlchemy 参数化，防注入。
- 日志不打印密码与完整 Token。

## 游戏模块（题库 + 成绩）

### 1. 数据

题库共 40 道（四类各 10 道，`level` 1–3），与 Android 端 `game/GarbageItem.kt` 的本地题库一一对应，统一定义在 `app/data/garbage_data.py`。以后扩充题目只改这个文件，Android 端不用动。

成绩表 `game_records`：

| 字段 | 类型 | 说明 |
| :--- | :--- | :--- |
| `id` | bigint 自增 | 主键 |
| `user_id` | bigint | 外键 → `users.id`，只能由 Token 决定 |
| `mode` | varchar(16) | `EASY` / `NORMAL` / `HARD` |
| `score` | int | 本局得分 |
| `correct_count` | int | 答对数 |
| `total_count` | int | 本局总题数 |
| `created_at` | datetime | 服务端时间 |

建表命令同 `python -m app.db.init_db`，会同时建 `users` 与 `game_records`。

### 2. 题库接口

#### GET /api/v1/garbage/list

不需要登录。可选参数 `category`（0 可回收 / 1 厨余 / 2 有害 / 3 其他）与 `level`（1–3）。

```json
{
  "success": true,
  "data": {
    "total": 40,
    "items": [
      {"id": 1, "name": "塑料矿泉水瓶", "emoji": "🧴", "category": 0, "level": 1, "image_key": "plastic_bottle"}
    ]
  },
  "message": "获取题库成功"
}
```

#### GET /api/v1/garbage/round?mode=EASY

随机抽一局题：`EASY` 8 题（只用 level 1）、`NORMAL` 12 题（level ≤ 2）、`HARD` 16 题（全量）。返回结构同上，另带 `mode` 与 `total_count`。

### 3. 成绩接口

#### POST /api/v1/game/records

请求头 `Authorization: Bearer <access_token>`。

```json
{"mode": "EASY", "score": 80, "correct_count": 8, "total_count": 8}
```

成功返回 201：

```json
{
  "success": true,
  "data": {
    "id": 1, "mode": "EASY", "score": 80,
    "correct_count": 8, "total_count": 8,
    "accuracy": 100.0, "created_at": "2026-11-30T19:12:41"
  },
  "message": "成绩保存成功"
}
```

服务端校验：`total_count` 必须等于该模式的题数（8/12/16），`correct_count ≤ total_count`，`score ≤ correct_count × 10`；不满足返回 422，无 Token 返回 401。

#### GET /api/v1/game/records/me?limit=20&offset=0

请求头同上。返回：

```json
{
  "success": true,
  "data": {
    "total": 2,
    "best_score": 160,
    "best_by_mode": {"EASY": 80, "HARD": 160},
    "records": [
      {"id": 2, "mode": "HARD", "score": 160, "correct_count": 16, "total_count": 16, "accuracy": 100.0, "created_at": "2026-11-30T19:12:41"}
    ]
  },
  "message": "获取游戏记录成功"
}
```

### 4. Android 对接说明

- 后端 `category` = Android `GarbageItem.type`（0–3），`level` 同名。
- `image_key` 对应 `drawable` 里的 `trash_<image_key>.png`，Android 端自己映射；没有图片时界面继续用 emoji。
- `mode` 用枚举名大写，可直接 `GarbageMode.valueOf(mode)`。
- 想把 `GarbageRepository.buildRound()` 换成网络数据，只改数据来源，`GameScreen` / `GameViewModel` 不用动。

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
