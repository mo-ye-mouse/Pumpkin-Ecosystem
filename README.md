# Campus Cloud Disk — 校园分布式去重网盘

> 基于 Chord DHT 一致性哈希 + TTTD 内容分块去重的校园云存储系统

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Spring Boot 3.5 + JPA + MySQL + Redis + JWT |
| 前端 | Vue 3 + TypeScript + Vite + Tailwind + shadcn-vue |
| 分布式 | Chord DHT (一致哈希环，O(log N) 路由) |
| 去重 | TTTD (Two Thresholds Two Divisors) 内容定义分块 |
| 浏览器自动化 | Playwright (课表爬取) |
| 构建 | Gradle (后端) + Vite (前端) |

## 项目结构

```
personal prj/
├── back/                          # Spring Boot 后端
│   └── src/main/java/com/example/d1/
│       ├── chord/                 # Chord DHT 协议核心 (9 文件)
│       ├── dedup/                 # TTTD 分块去重引擎 (2 文件)
│       ├── controller/            # REST API 控制器
│       ├── service/               # 业务逻辑层
│       ├── entity/                # 数据模型
│       ├── repository/            # JPA 数据访问
│       ├── config/                # CORS 配置
│       └── util/                  # JWT 工具类
│
├── PC_front/                      # Vue 3 前端
│   └── src/
│       ├── views/workspace/       # 工作台页面 (课表/网盘/Chord)
│       ├── components/            # UI 组件
│       └── api/                   # API 封装
│
├── chord/                         # Chord DHT 原始实现 (MIT License)
│   ├── Node.java                  # 核心节点 (32项 finger table)
│   ├── Helper.java                # SHA-1 哈希 + 网络通信
│   └── ...
│
├── chord-integration/             # 整合代码快照 (参考用)
│   └── README.md                  # 快照说明
│
└── .gitignore
```

## 核心功能

### 1. 网盘文件管理
- 文件上传 (分片 + 秒传) / 下载 / 预览
- 文件夹管理、分享链接、回收站
- JWT 用户认证

### 2. 校园课表同步
- CAS 登录 → Playwright 爬取课表 → 周视图展示
- 服务端口: `cas-server.mjs:8081`

### 3. 分布式去重存储
- **Chord DHT**：一致哈希环路由，文件块按 MD5 哈希定位到环上节点
- **TTTD 分块**：2KB-16KB 可变长内容定义分块，相同内容块只存一份
- **去重效果**：重复内容块引用计数 +1，删除时递减，零引用时移除

```
上传流程: 文件 → TTTD分块 → MD5去重 → Chord定位节点 → 存储
下载流程: 块清单 → Chord定位 → 逐块读取 → 拼接还原
```

### 4. 登录加入环
用户登录时自动关联 Chord 环节点信息，可在前端「分布式网络」页面查看环状态。

## 快速开始

### 环境要求
- Java 17+ / Gradle（后端）
- Node.js 20+（前端）
- MySQL 8.0 / Redis（数据库 + 缓存）
- Docker（可选，运行 MySQL/Redis）

### 1. 启动后端

```bash
cd back
# 确保 MySQL 已运行且 CLOUD_PAN 库存在
gradlew bootJar
java -jar build/libs/d1-0.0.1-SNAPSHOT.jar
# 后端运行在 http://localhost:8080
```

Chord 节点自动启动（配置见 `application.properties` 中的 `chord.port`）。

### 2. 启动前端

```bash
cd PC_front
npm install
npm run dev
# 前端运行在 http://localhost:5173
```

### 3. 启动课表爬取服务（可选）

```bash
cd PC_front
node cas-server.mjs
# 服务端口 8081，使用 Playwright + Chrome 自动登录 CAS
```

## API 概览

| 端点 | 说明 |
|------|------|
| `POST /api/user/login` | 用户登录（返回 Chord 节点信息） |
| `POST /api/files/upload-chunk` | 文件分片上传 |
| `POST /api/files/merge-chunks` | 合并分片 |
| `POST /api/dedup/upload` | TTTD 去重上传 |
| `GET /api/dedup/stats` | 去重统计 |
| `GET /api/chord/status` | Chord 环状态 |
| `POST /api/schedule/login` | CAS 课表登录 (8081端口) |

## License

Chord DHT 原始实现 — MIT License (© Chuan Xia)
其余代码 — 校园项目
