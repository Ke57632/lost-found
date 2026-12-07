# 校园失物招领智能匹配系统

面向全校师生与平台管理员的失物招领平台。后端 Spring Boot 3 + JPA + Redis，前端 Vue 3（uni-app H5），大屏 ECharts，接入 DeepSeek 大模型做语义匹配，并具备完整的**认领审批 + 线下核销 + 站内消息**闭环。

> 在线演示：<http://101.37.19.33/>（阿里云 ECS，Ubuntu 24.04，2C4G）。管理员演示账号 `admin / 123456`。

## 1. 功能总览

| 模块 | 说明 |
|---|---|
| 首页失物招领墙 | 失物 / 拾物分栏浏览，图片卡片 + 关键词/类别筛选 + 详情弹层（描述、地点、时间、联系方式），拾物可直接发起认领；顶部提供登录 / 当前账号入口，仅管理员显示「后台管理」 |
| 首页 AI 找物 | 用自然语言描述丢失或捡到的物品（如「昨天在图书馆丢了一把黑色雨伞」），AI 在待处理记录中语义比对并给出候选与理由；大模型不可用时自动降级为关键词匹配 |
| 失物 / 拾物发布 | 标题、类别、描述、地点、时间、图片、联系方式；发布、认领均记录在当前登录账号下，未登录会跳转登录；发布后异步触发 AI 匹配 |
| AI 智能语义匹配 | DeepSeek 对失物与拾物描述做语义相似度评分并给出理由；无 Key / 超时 / 异常时自动降级为规则评分 |
| 匹配结果管理 | 匹配记录幂等落库（`uk_lost_found`），后台可确认 / 驳回，确认后同步物品状态 |
| 认领与审批 | 失主发起认领 → 拾主或管理员审核 → 生成 6 位核销码 → 线下核销 → 双方物品状态闭环 |
| 站内消息 | AI 匹配、收到认领、审核通过 / 驳回、核销完成时给相关用户发站内信，支持未读数、单条已读、全部已读；登录后首页在「我的」入口显示未读角标，并以提示卡展示未读消息 |
| 数据可视化大屏 | 失物 / 拾物总数、AI 匹配次数、成功率、**平均找回时长**、近 7 天趋势、区域 TOP5、类别占比、最近匹配实时滚动 |
| 后台管理 | 数据概览、失物管理、拾物管理、匹配记录、认领审批、用户管理；支持管理员直接新增用户、删除用户（同时清理其发布记录、认领和站内消息） |

## 2. 技术栈

- 后端：Java 21、Spring Boot 3.5、Spring Data JPA、Spring Data Redis、Validation、Lombok、springdoc-openapi
- 数据库：MySQL 5.7 / 8.0（utf8mb4）
- 缓存：Redis（登录令牌、大屏概览缓存）
- AI：DeepSeek `deepseek-chat`（OpenAI 兼容 HTTP 接口）
- 前端：Vue 3 + uni-app（H5）、ECharts 6、Axios/uni.request
- 构建：Maven Wrapper 3.9.16、Vite 5、Node 24

## 3. 目录结构

```
LostAndFound-System/
├── backend/                 Spring Boot 后端
│   └── src/main/java/com/campus/lostfound/
│       ├── common/          统一返回、异常、分页
│       ├── config/          CORS、异步线程池、AI 配置
│       ├── controller/      Item / Match / Claim / Notification / Dashboard / Admin / User / File
│       ├── dto/             请求与展示对象
│       ├── entity/          User、ItemLost、ItemFound、MatchRecord、ClaimRecord、Notification
│       ├── event/ listener/ 发布事件 → 事务提交后异步匹配
│       ├── repository/      JPA 仓储
│       ├── service/         业务接口与实现
│       └── utils/           DeepSeek 调用、规则兜底评分、密码哈希
├── frontend/                Vue3 + uni-app H5（大屏 / 后台 / 学生端 / 个人中心）
├── sql/
│   ├── schema.sql           全新建库建表
│   ├── demo_data.sql        演示数据（含认领、消息、匹配记录）
│   └── upgrade-*.sql        已有数据库升级脚本
├── backend/src/main/java/com/campus/docs/
│   ├── Postman-Collection.json  接口调试集合
│   ├── 环境搭建报告.md           开发环境与验证记录
│   └── uml/                     PlantUML 源文件与 PNG 图片
├── deploy/                  阿里云 ECS 部署配置（Nginx、systemd、env 模板）
├── docs/毕业设计报告/          毕业设计论文、答辩 PPT、中期检查报告
└── tools/start-env.ps1      一键检查/启动 MySQL、Redis、后端、前端（按需修改路径）
```

## 4. 快速启动

### 4.1 环境

- JDK 21（项目按 Java 21 编译）
- MySQL 5.7 / 8.0，服务已启动
- Redis（Windows 可用 `D:\redis\redis-server.exe`）
- Node 18+（推荐 20/24）

### 4.2 初始化数据库

```powershell
cd D:\默认项目\LostAndFound-System
mysql -uroot -proot --default-character-set=utf8mb4 -e "source sql/schema.sql"
mysql -uroot -proot --default-character-set=utf8mb4 -e "source sql/demo_data.sql"
```

> PowerShell 不支持 `<` 输入重定向，上面用 MySQL 的 `source` 命令执行脚本（cmd 下同样可用）。

已有数据库只升级认领/消息表（和账号体系表）：

```powershell
mysql -uroot -proot --default-character-set=utf8mb4 -e "source sql/upgrade-claim-notify.sql" lost_and_found
mysql -uroot -proot --default-character-set=utf8mb4 -e "source sql/upgrade-user-auth.sql" lost_and_found
mysql -uroot -proot --default-character-set=utf8mb4 -e "source sql/upgrade-relative-image-url.sql" lost_and_found
```

### 4.3 启动 Redis

```powershell
D:\redis\redis-server.exe
D:\redis\redis-cli.exe ping   # PONG
```

### 4.4 启动后端

```powershell
cd backend
$env:DEEPSEEK_API_KEY = "sk-你的key"   # 可选；本地也可直接写入 application-local.yml
.\mvnw.cmd spring-boot:run
```

- 默认激活 `local` profile，读取 `backend/src/main/resources/application-local.yml`
  （已加入 `.gitignore`，**不要提交真实 Key**）；环境变量 `DEEPSEEK_API_KEY` 优先级更高。
- 未配置 Key 时，发布匹配与首页 AI 找物都会自动走规则 / 关键词兜底，不影响演示。

- 接口地址：<http://localhost:8080>
- Swagger：<http://localhost:8080/swagger-ui.html>
- 数据库密码可用环境变量覆盖：`DB_USER` / `DB_PASSWORD`（默认 root/root）

### 4.5 启动前端

```powershell
cd frontend
npm install
npm run dev:h5
```

| 页面 | 地址 |
|---|---|
| 首页（失物招领墙） | <http://127.0.0.1:5175/#/pages/home/home> |
| 数据大屏 | <http://127.0.0.1:5175/#/pages/dashboard/dashboard> |
| 学生发布 | <http://127.0.0.1:5175/#/pages/publish/publish> |
| 个人中心（认领 / 消息） | <http://127.0.0.1:5175/#/pages/my/my> |
| 登录 | <http://127.0.0.1:5175/#/pages/login/login> |
| 后台管理 | <http://127.0.0.1:5175/#/pages/admin/admin> |

> 直接访问 <http://127.0.0.1:5175/> 会进入首页。演示图片打包在后端
> `backend/src/main/resources/static/demo/`，`demo_data.sql` 中的 `image_url` 使用
> `/demo/*.svg` 相对路径；开发环境由 Vite 代理 `/demo`，生产环境由 Nginx 反向代理。

### 4.6 演示账号

| 账号 | 密码 | 角色 |
|---|---|---|
| admin | 123456 | 管理员 |
| zhangsan | 123456 | 学生（张同学） |
| lisi | 123456 | 学生（李同学） |
| wangwu | 123456 | 学生（王同学） |

> 密码使用 PBKDF2 哈希存储，数据库不保存明文。

## 5. 核心流程

### 5.1 AI 匹配

```
发布失物/拾物
  → 保存记录
  → 事务提交后发布 ItemPublishedEvent
  → @Async matchExecutor 异步执行
  → 候选召回（同类别 + 时间窗 + 待处理 + LIMIT）
  → DeepSeek 语义打分（失败/超时/无 Key → 规则评分）
  → 阈值过滤（默认 0.6）、单条最多保留 3 条
  → INSERT IGNORE 幂等落库
  → 通知双方站内信
  → 大屏缓存失效
```

- 候选召回先缩范围，避免把全表交给大模型，控制 token 成本与响应时间。
- `match_record.uk_lost_found` 唯一索引保证重复匹配不会产生重复记录。
- 规则兜底综合类别、标题相似度、地点、时间差，答辩现场不依赖外网也能演示。

### 5.2 认领状态机

```
0 待审核 ──通过──> 1 已通过 ──核销──> 3 已核销
    └────驳回────> 2 已驳回（可重新发起）
```

- 只有失主本人能发起认领；只有拾主或管理员能审核 / 核销。
- 审核通过生成 6 位核销码；核销时拾主录入认领人出示的码，管理员可强制核销。
- 核销完成：失物 `status=2`（已找回），拾物 `status=2`（已归还），双方收到站内信。
- 平均找回时长 = 已核销认领的 `complete_time - COALESCE(lost_time, create_time)` 均值。

### 5.3 Redis 的真实用途

1. 登录令牌：`lf:token:{token}` → userId，7 天过期，支持退出登录。
2. 大屏概览缓存：`dashboard:overview`，30 秒 TTL；发布物品、确认匹配、认领审核 / 核销、后台删除时主动 `evictCache()`。
3. 缓存读写均包 try/catch，Redis 故障不影响主业务。

## 6. 主要接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/user/register` | 学生注册 |
| POST | `/api/user/login` | 账号密码登录，返回 token |
| GET | `/api/user/me` | 当前登录用户（Bearer token） |
| POST | `/api/item/lost` / `/api/item/found` | 发布失物 / 拾物 |
| GET | `/api/item/lost` / `/api/item/found` | 分页、类别、关键词筛选 |
| GET | `/api/item/my/lost` / `/api/item/my/found` | 我的发布 |
| POST | `/api/ai/search` | 首页 AI 找物：`{ query }` → `{ reply, source, items }`，`source` 为 `ai` / `rule` |
| POST | `/api/match/lost/{id}` / `/api/match/found/{id}` | 手动触发单条匹配 |
| POST | `/api/match/scan` | 全量扫描待处理失物 |
| POST | `/api/claim/apply` | 发起认领 |
| GET | `/api/claim/my?userId=` | 我参与的认领（失主 / 拾主） |
| PUT | `/api/claim/{id}/audit` | 审核认领 |
| PUT | `/api/claim/{id}/verify` | 线下核销 |
| GET | `/api/notification?userId=` | 站内消息分页 |
| GET | `/api/notification/unread?userId=` | 未读数 |
| PUT | `/api/notification/{id}/read?userId=` | 单条已读 |
| PUT | `/api/notification/read-all?userId=` | 全部已读 |
| GET | `/api/admin/user` | 后台用户分页 |
| POST | `/api/admin/user` | 管理员新增用户（账号 / 密码 / 昵称 / 手机号 / 角色） |
| DELETE | `/api/admin/user/{id}` | 管理员删除用户（清理关联数据，不能删除当前账号或最后一个管理员） |
| GET | `/api/admin/claim` | 后台认领分页 |
| PUT | `/api/admin/claim/{id}/audit` / `verify` | 管理员审核 / 核销 |
| GET | `/api/dashboard/overview` | 大屏概览（含 `avgRecoveryHours`） |
| GET | `/api/dashboard/trend` / `category` / `location` / `recent` | 大屏图表数据 |

完整请求示例见 `backend/src/main/java/com/campus/docs/Postman-Collection.json`。

## 7. 数据库表

| 表 | 作用 |
|---|---|
| `sys_user` | 用户（学生 / 管理员），账号密码、openid、角色 |
| `item_lost` | 失物：标题、类别、描述、地点、丢失时间、图片、状态 |
| `item_found` | 拾物：字段与失物对称，状态为待认领 / 已匹配 / 已归还 / 已关闭 |
| `match_record` | AI / 规则匹配记录：分数、理由、来源、耗时、状态 |
| `claim_record` | 认领申请：失物、拾物、认领人、拾主、状态、审核意见、核销码、时间 |
| `notification` | 站内消息：接收人、类型、标题、内容、业务关联、已读标记 |

## 8. 构建与部署

> 云服务器部署完整步骤见 [`deploy/README.md`](deploy/README.md)，包含阿里云 ECS、Ubuntu、JDK 21、MySQL、Redis、Nginx、systemd、安全组和上线检查清单。当前线上环境为阿里云 ECS（Ubuntu 24.04.5 LTS，2 核 4 GB），公网地址 <http://101.37.19.33/>。

```powershell
# 后端（本地开发）
cd backend
.\mvnw.cmd clean package
java -jar target\lostfound-0.0.1-SNAPSHOT.jar

# 云端部署：使用 -Pprod 排除 application-local.yml，避免把本地 Key 打进 jar
.\mvnw.cmd clean package -Pprod -DskipTests

# 前端 H5
cd frontend
npm run build:h5
# 产物在 dist/build/h5，交给 Nginx 托管
```

部署时注意：

- 前端默认使用相对路径 `/api`：开发环境由 Vite 代理 `/api`、`/files`、`/demo` 到 8080，生产环境由 Nginx 反向代理；如需直连后端，可设置 `VITE_API_BASE`。
- 通过 `APP_UPLOAD_DIR` 指定可写的持久化上传目录，通过 `APP_BASE_URL` 指定公网访问地址。
- 生产环境通过 `DEEPSEEK_API_KEY` 环境变量注入，禁止把 `application-local.yml` 或真实 Key 提交到仓库。
- 前端是 SPA，Nginx 需要 `try_files $uri $uri/ /index.html;`。

## 9. 演示脚本（约 4 分钟）

1. 打开首页「失物招领墙」，切换失物 / 拾物，按类别或关键词搜索，点开卡片查看图片与详细描述。
2. 在首页「问问 AI」输入「昨天在图书馆丢了一把黑色雨伞」，展示 AI 返回的候选、置信度与理由，点候选直接打开详情。
3. 从首页右上角登录 `zhangsan`，页面显示当前账号；在拾物详情点「我要认领」，选择自己登记过的失物并提交（发布与认领均自动使用当前账号）。
4. 打开数据大屏，说明 5 个指标、3 张图、最近匹配滚动。
5. 学生端以 `zhangsan` 发布一条“红色耐克水杯 / 操场”，3~5 秒后出现匹配卡片。
6. 点击“发起认领”，到个人中心查看认领状态为“待审核”。
7. 切换到拾主 `lisi`，在个人中心通过申请，页面出现 6 位核销码。
8. 切回 `zhangsan` 查看核销码；拾主录入核销码完成核销，双方状态变为“已归还/已找到”。
9. 回到首页，「我的」入口展示未读角标和「你有 N 条未读消息」提示，点击直接进入站内消息，展示匹配通知、审核通知、核销通知。
10. 用 `admin` 登录，首页 / 发布页 / 个人中心才出现「后台管理」入口；进入后台展示全量认领记录和核销码，大屏平均找回时长随之更新。
11. 在后台「用户管理」点击「新增用户」创建一个学生账号，再用该账号登录验证；对测试账号点击「删除」演示用户清理。

## 10. 已知限制与后续方向

- 当前演示环境通过 `userId / operatorId` 标识操作人，生产环境应统一改为 JWT + Spring Security 拦截器，并在服务端从令牌解析身份。
- 图片存储为本地目录，生产建议接对象存储（OSS/COS）并做图片压缩。
- 大屏概览按 30 秒缓存 + 主动失效，极端并发下可增加分布式锁防止缓存击穿。
- AI 匹配为异步任务，若需要更高可靠性可引入消息队列（RabbitMQ/RocketMQ）和失败重试表。

## 11. 文档与报告

| 文档 | 路径 |
|---|---|
| 项目说明 | `README.md` |
| 环境搭建报告 | `backend/src/main/java/com/campus/docs/环境搭建报告.md` |
| 接口调试集合 | `backend/src/main/java/com/campus/docs/Postman-Collection.json` |
| UML 图 | `backend/src/main/java/com/campus/docs/uml/` |
| 毕业设计论文 | `docs/毕业设计报告/校园失物招领智能匹配系统-毕业设计论文.docx` |
| 答辩 PPT | `docs/毕业设计报告/校园失物招领智能匹配系统-答辩PPT.pptx` |
| 毕业设计中期检查报告 | `docs/毕业设计报告/校园失物招领智能匹配系统-毕业设计中期检查报告.docx` |
