# 酒店筛选助手

基于 Spring AI Alibaba Workflow、Spring Boot、MyBatis、H2 和 Vue 的酒店筛选演示项目。模型负责需求提取和基于证据的排序，后端固定编排查询、筛选及复核。

## 主要流程

1. 模型提取本轮结构化需求补丁，后端校验并合并。价格、设施和评价偏好按优先、一般、次要三档提取；用户没有标明档位时记为一般。一般档字段统一使用 general 前缀。已保存会话里的 preferredMaxPricePerNight、preferredMinPricePerNight、preferredAmenities 和 reviewPreferences 仍可读取。城市按后端行政区划常量校验，支持省略“市”，无法识别时先追问，不视为无库存。缺少城市或日期时按实际缺失项追问；上一轮追问目的地且用户只回答城市名称时，后端直接采用该城市，例如“杭州”。上一轮追问退房日期且仅缺退房日期时，支持直接回复“11月21日”。用户没有给出年份时，后端把入住和退房分别补成该月日不早于今天的最近年份，2 月 29 日会跳过不存在这一天的年份；明确写出的年份保持不变。入住日早于今天时仍按该日期查询库存，便于用已有演示数据复现。日期、路线目的地或其他信息不清时也先追问。
2. 后端查询完整入住区间库存，在同一房型上筛选优先和一般价格、设施，维护本轮确认候选。未知价格或设施不计入确认候选，也不能当作已证实不满足。
3. 存在本次或适用的长期评价偏好时逐条匹配候选酒店全部评价，后端按评价时间加权统计相关评价的同意和反对，并优先采用本用户对该酒店的最新明确评价；有明确路线目的地时查询从酒店到该地点的高德路线。
4. 模型根据候选和可用证据排序，后端检查排序并复核酒店、房型和筛选条件，生成推荐卡片。模型对评价和排序理由的语义判断未由后端逐项核实。排序没有覆盖全部可推荐酒店（最多三家）时，不展示该结果，也不记为处理失败。
5. 确认候选少于三家，或排序没有覆盖全部可推荐酒店时，若已有库存证明调整单一价格或设施条件可能增加候选，则询问用户；候选少于三家且排序有效时仍先展示已有结果。明确修改后下一轮重新查询；拒绝后不重复询问同一条件及其相同值。没有可调整证据时，未覆盖的排序按无库存返回。
6. 区分 `NO_INVENTORY`（无完整入住库存）与 `NO_FILTER_MATCH`（有库存但无确认合格候选）；服务错误不是空结果。不可用的路线不会用模拟数据替代。

评价匹配按相关评价的时间加权计算比例，而不是按人数。距今不超过 180 天的评价权重为 3，超过 180 天且不超过 365 天的为 2，更早或缺少评价时间的为 1。加权同意大于 0 且不少于加权反对的两倍才判为符合，没有同意或反对时为未知。本用户对该酒店的最新明确评价优先于加权统计。源评价没有时间，因此导入评价都使用基准权重 1；用户新提交的评价带有时间，近期评价会获得更高权重。

后端只从仍存在的会话用户消息提取长期偏好，并按消息计数，每条消息对同一偏好最多计一次，保存最多两个高频偏好；并列时按最近记录，再按类型和名称排序。酒店评价不进入长期偏好。发送消息后更新，下一轮排序时使用。本次要求与长期偏好冲突时，本次要求优先；模型综合评分，不设固定加分。删除会话后，其中的用户消息不再计入，并在下次更新时从长期偏好中去掉。偏好提取和冲突判断的语义不由后端独立核验。前端使用共享演示用户，项目没有身份认证或用户间隐私隔离。

对被模型误放到设施字段的已知安静、卫生类描述，后端将其转为相应优先级的评价偏好；无法识别的设施记为未知，不向用户追问，也不作为筛选条件。旧会话中误存为未知设施的这两类描述会恢复为一般评价偏好（原优先级未保存，无法还原）。

观察结果首项列出本会话已经执行过的工作流节点，按固定顺序累计；未执行的节点不显示。后续轮次保留此前经过的节点，因此某一轮未再计算距离或匹配评价时，这些节点仍会留在列表中。升级前的会话只从下一条消息开始累计。各节点在本轮的状态和说明仍分别列出。页面在每一项完成后立即显示，不必等整轮结束；历史会话仍展示最近一轮的完整观察结果。观察结果还包含每轮后端工作流耗时（不含工作流前后的长期记忆更新、会话持久化和网络传输）；历史会话保留最近一轮的耗时。

每条成功处理的助手回复旁显示本轮后端处理耗时：从进入消息接口至该轮长期记忆更新完成，不含后续评估结果写入、事务提交和网络传输。该耗时包含模型调用、库存查询等，不是单次模型调用耗时。历史消息保留各自的耗时；旧消息、初始欢迎语和评价反馈没有可用耗时，不显示该项。

观察结果中的评估模块按会话累计消息处理：

- 模型调用次数累计各轮，包括记忆提取及 JSON 格式重试，但不包含模型客户端内部的 HTTP 重试。
- 满足硬条件率为各轮通过最终复核的推荐酒店数之和除以各轮推荐酒店数之和；重复推荐分别计数。系统只展示已通过复核的酒店，因此该值通常为 100%，不是对筛选召回率的评估。无推荐时显示“—”。
- 满足偏好率累计各轮推荐酒店与偏好项的已满足项数除以全部项数，重复推荐分别计数，未知计入分母并单独显示。包括卡片中的优先和一般价格、优先和一般设施、次要价格和设施、无法识别的设施、公共交通偏好、评价匹配结果和适用的长期偏好；各来源分别计数，长期设施仅对可识别的设施名称核验，其他长期偏好记为未知。评价语义由模型判断，指标并非人工评测结果；无偏好时显示“—”。
- 会话错误率为该会话已进入消息处理的失败请求数除以已进入处理的消息请求总数；澄清、无库存和无匹配不算错误。网络未到达后端、接口参数校验失败及评估记录写入失败无法计入。无推荐或失败的轮次不改变已累计的满足率。
- 旧会话此前只保存最近一次消息的评估值，更早轮次无法补算；保留已有值并继续累计，界面标记为不完整。错误率仍按已记录请求累计。评估接口暂保留原累计耗时字段以兼容旧客户端，但界面不再展示。

## 列表页查询

首页可按城市、入住日期和退房日期查询酒店列表。前端调用 `GET /api/hotels?city=...&checkIn=...&checkOut=...`；后端仅返回同一酒店至少有一个房型覆盖整个入住区间的结果。点击列表项可进入该酒店详情页。

## 中英文切换

页面右上角可切换中文和英文。界面文案立即切换；酒店信息、评价和对话等动态内容使用浏览器本地模型翻译，原始输入和后端存储不变。首次翻译需从 `hf-mirror.com` 下载对应方向的模型和资源，可能需要较长时间及较多网络流量，浏览器通常会缓存模型；模型下载服务可以看到访问请求，但不会收到待翻译文本。模型在本机运行，不向额外翻译服务发送会话或评价内容。

翻译期间显示进度；下载或推理失败时显示原文及重试按钮。机器翻译仅供参考，可能改变名称、数字或含义；将鼠标悬停在译文上可查看原文。

## 工作流观察项

| 观察项 | 用途 |
| --- | --- |
| `visited_nodes` | 本会话已执行的工作流节点，跨轮累计 |
| `requirement_analysis` | 解析本轮需求补丁，并列出分析后仍保留的结构化参数 |
| `memory_fetch` | 读取当前长期偏好，并列出偏好内容；没有偏好时显示“无” |
| `hotel_list` | 查询完整入住区间库存并筛选硬条件 |
| `distance_calculation` | 查询从酒店到路线目的地的高德路线及路线步骤 |
| `review_matching` | 按需逐条匹配候选酒店评价，并按时间加权统计结果，供模型排序参考 |
| `multiple_ranking` | 对后端硬条件筛选后的候选排序 |
| `recommendation_validation` | 独立复核最终推荐 |
| `condition_relax` | 候选不足且有单项调整证据时征询用户 |

各能力由后端代码实现，并由 `StateGraph` 固定编排，不由模型自主选择。
需求提取或排序的模型响应不是有效 JSON 时，后端会重新请求一次；仍无效则返回错误，不接受未经校验的结果。
后端 INFO 日志使用每次消息请求的随机标识串联会话锁、长期记忆、库存筛选、路线查询和模型调用；模型日志显示阶段、调用序号、尝试次数及耗时，评价匹配还显示偏好和批次进度。这些进度日志不输出用户消息、评价内容或模型密钥。模型 HTTP 连接超时默认 10 秒、读取空闲超时默认 60 秒，可分别通过 `HOTEL_LLM_CONNECT_TIMEOUT` 和 `HOTEL_LLM_READ_TIMEOUT` 配置（如 `10s`、`60s`，须大于零）。超时不自动重试并返回 504；其他暂时性模型服务错误仍使用 Spring AI 的重试配置。这些超时针对单次 HTTP 调用，并非整轮查询的总时间上限；一轮可能包含多次模型调用。高德每次 MCP 调用在收到第一条完整结果后即返回，不再等待连接关闭。无论是否已经开始返回，30 秒内没有结果都会结束该次路线查询，不生成替代路线。同一会话的下一条消息要等这一轮结束并放开会话锁后才会继续。

## 数据与限制

酒店数据来自 `dataset/酒店数据四表.xlsx`，应用使用离线生成的 SQL seed，不在启动期间解析 Excel。数据仅用于可复现演示，不代表实时价格、房态或预订结果；缺失字段以未知处理，来源没有提供的币种不会由界面臆测。

城市常量包含直辖市、地级市、县级市和港澳目的地，不包含自治州、地区或盟。内地名单依据[民政部 2023 年县以上行政区划代码](https://www.mca.gov.cn/mzsj/xzqh/2023/202301xzqh.html)，台湾城市依据[县市](https://api.nlsc.gov.tw/other/ListCounty)和[乡镇市区](https://data.gov.tw/dataset/102013)公开资料；名单为静态快照，行政区划变更需手动更新。合法城市没有酒店时会返回无库存。

库存数据按原始库存行顺序平均分配到 2026-11-20、2026-11-25、2026-11-28 和 2026-11-30 四个单晚日期，保留原库存行数及酒店、房型和价格等信息。每行只代表一晚库存；这些日期之间没有连续的每日库存，不能据此拼接多晚行程。

用户提出路线或距离需求但未明确提供目的地时，Agent 会先追问路线目的地。「在某地附近」时，该地点就是路线目的地。路线查询只在目的地明确后执行，方向是从酒店到该地点。需要在本机配置高德密钥；未配置或服务失败时不生成替代路线。项目不实现真实房态交易、预订、支付或身份认证。

## 数据库表结构

数据库初始化定义见 `backend/app/src/main/resources/schema.sql`。下表描述全新初始化后的结构；该脚本也包含用于兼容旧 H2 数据库的 `ALTER TABLE` 语句。除特别注明外，字段均允许为空。
旧数据库启动时会将 `hotel_detail` 中的省份、区县迁移到 `hotel` 并删除旧列；已有的 `hotel` 值优先保留。种子数据仍按工作簿在启动时更新。

### 酒店与业务数据

| 表 | 字段 | 类型 | 约束与说明 |
| --- | --- | --- | --- |
| `hotel` | `id` | `BIGINT` | 主键；本地酒店 ID |
|  | `source_id` | `VARCHAR(32)` | 非空、唯一；源数据酒店 ID |
|  | `name` | `VARCHAR(255)` | 非空；酒店名称 |
|  | `city` | `VARCHAR(80)` | 非空；城市 |
|  | `province` / `district` | `VARCHAR(80)` | 省份、区县 |
|  | `address` | `VARCHAR(500)` | 地址 |
|  | `rating` | `DECIMAL(3,1)` | 评分；缺失时为空 |
|  | `image` | `VARCHAR(1000)` | 图片地址 |
|  | `amenities` | `VARCHAR(1000)` | 设施文本，非空，默认空字符串 |
|  | `keywords` | `VARCHAR(1000)` | 搜索关键词 |
| `hotel_detail` | `hotel_id` | `BIGINT` | 主键，同时外键引用 `hotel.id`；与酒店一对一 |
|  | `longitude` / `latitude` | `DECIMAL(13,9)` / `DECIMAL(12,9)` | 经纬度 |
|  | `opening_year` / `renovation_year` | `INT` | 开业年份、装修年份 |
|  | `phone` | `VARCHAR(80)` | 联系电话 |
|  | `gym`、`laundry`、`parking`、`luggage_storage`、`robot_service`、`restaurant`、`taxi_service`、`meeting_room`、`accessibility` | `BOOLEAN` | 酒店级设施；`NULL` 表示未知 |
| `room_offer` | `id` | `BIGINT` | 主键 |
|  | `hotel_id` | `BIGINT` | 非空；外键引用 `hotel.id` |
|  | `room_name` | `VARCHAR(255)` | 房型名称 |
|  | `price_per_night` | `DECIMAL(10,2)` | 每晚价格；缺失时为空 |
|  | `breakfast`、`hair_dryer`、`towels` | `BOOLEAN` | 房型级早餐、吹风机和毛巾信息；`NULL` 表示未知 |
|  | `available_on` | `DATE` | 非空；该库存记录对应的单晚日期，查询整段入住库存以此字段为准 |
|  | `available_from` / `available_to` | `DATE` | 库存日期范围字段；导入数据中每条记录只表示一晚 |
|  | `inventory_source_hotel_id` | `VARCHAR(32)` | 工作簿库存表中的原始酒店 ID，用于追溯映射 |
| `review` | `id` | `BIGINT` | 自增主键 |
|  | `hotel_id` | `BIGINT` | 非空；外键引用 `hotel.id` |
|  | `source_review_id` | `VARCHAR(32)` | 源评价 ID |
|  | `user_id` / `user_name` | `VARCHAR(120)` | 源评价用户标识和用户名 |
|  | `rating` | `INT` | 评价评分；缺失时为空 |
|  | `content` | `VARCHAR(4000)` | 评价内容 |
|  | `created_at` | `TIMESTAMP` | 评价时间；源数据缺失时为空 |

### 会话数据

| 表 | 字段 | 类型 | 约束与说明 |
| --- | --- | --- | --- |
| `agent_session` | `id` | `VARCHAR(36)` | 主键；会话 ID |
|  | `user_id` | `VARCHAR(120)` | 非空；会话所属用户 |
|  | `title` | `VARCHAR(120)` | 会话标题 |
|  | `state` | `VARCHAR(40)` | 非空；会话状态 |
|  | `pending_relaxation` | `VARCHAR(40)` | 待用户确认的条件放宽项 |
|  | `workflow_version` | `INT` | 工作流版本；旧版本会话仅可查看或删除 |
|  | `requirements_json` / `latest_reply_json` | `TEXT` | 非空；当前需求和最近回复的 JSON |
|  | `created_at` / `updated_at` | `TIMESTAMP` | 非空；创建和更新时间 |
| `agent_message` | `id` | `BIGINT` | 自增主键 |
|  | `session_id` | `VARCHAR(36)` | 非空；外键引用 `agent_session.id`，删除会话时级联删除消息 |
|  | `role` | `VARCHAR(10)` | 非空；消息角色 |
|  | `content` | `TEXT` | 非空；消息正文 |
|  | `created_at` | `TIMESTAMP` | 非空；消息创建时间 |
|  | `duration_millis` | `BIGINT` | 可空；助手消息的本轮后端处理耗时，旧消息及非查询回复为空 |
| `session_evaluation` | `session_id` | `VARCHAR(36)` | 主键；删除会话时级联删除 |
|  | `request_count` / `error_count` | `BIGINT` | 非空；会话消息请求和失败数 |
|  | `duration_millis` / `model_calls` | `BIGINT` / `INT` | 会话累计耗时和模型调用数 |
|  | `hard_satisfied` / `hard_total` | `INT` | 各轮推荐酒店中满足硬条件的累计数量及总数 |
|  | `preference_satisfied` / `preference_total` / `preference_unknown` | `INT` | 各轮满足、总计和未知偏好项数的累计值 |
|  | `history_complete` | `BOOLEAN` | 非空；旧会话缺少历史评估数据时为 false |
| `user_preference_memory` | `user_id` | `VARCHAR(120)` | 主键；演示用户标识 |
|  | `preferences_json` / `updated_at` | `TEXT` / `TIMESTAMP` | 非空；最多两个长期偏好及其更新时间 |
| `user_preference_event` | `user_id` / `source_type` / `source_id` | `VARCHAR(120)` / `VARCHAR(10)` / `BIGINT` | 联合主键；已处理的用户消息 |
|  | `occurred_at` / `preferences_json` | `TIMESTAMP` / `TEXT` | 来源时间和提取的偏好；来源消息删除后不再计入 |

`hotel_detail` 的 `hotel_id` 同时是主键和外键。酒店设施与房型设施分开存储；筛选房间级硬条件时，必须由同一房型满足。`room_offer` 的可订性按同一酒店、同一房型在 `checkIn`（含）至 `checkOut`（不含）的每个 `available_on` 日期均有记录来判断。

## 目录结构

```text
agent/                         Workflow Agent Maven 模块
  src/main/java/.../agent/     模型提示词及 StateGraph 编排
backend/
  pom.xml                      Maven Reactor，统一构建 Agent 与后端模块
  core/                        领域模型、技能业务逻辑、数据库访问和酒店查询 API
  app/                         Spring Boot 启动入口、会话 API/服务、配置、SQL seed 和测试
  scripts/                     离线数据转换脚本
frontend/                      Vue 用户界面与 Vite 配置
dataset/                       原始酒店数据工作簿
```

依赖方向为 `agent -> backend/core`、`backend/app -> agent + backend/core`；核心业务模块不依赖 Agent 模块。`backend/pom.xml` 聚合这三个 Maven 模块。

## 本地运行

需要 Java 17+、Maven 和 Node.js/npm。

1. 在仓库根目录创建 `.env`（可复制 [.env.example](./.env.example)），配置 `HOTEL_LLM_BASE_URL`、`HOTEL_LLM_API_KEY`、`HOTEL_LLM_MODEL`。路线查询另需填写 `amap_key`。不要提交实际密钥，也不要覆盖已有 `.env`。
   `HOTEL_LLM_BASE_URL` 应填写 OpenAI 兼容服务的基础地址；Spring AI 默认会在其后追加 `/v1/chat/completions`。例如完整接口为 `https://example.com/provider/v1/chat/completions` 时，基础地址应填写 `https://example.com/provider`，不要包含 `/v1/chat/completions`。如果服务使用不同的接口路径，需另行配置 `spring.ai.openai.chat.completions-path`。
2. 在仓库根目录构建后端：

   ```sh
   mvn -f backend/pom.xml -pl app -am package
   ```

   然后在同一个终端切换到 `backend/app` 并运行可执行 jar：

   ```sh
   cd backend/app
   java -jar target/hotel-selection-backend-app-0.1.0-SNAPSHOT.jar
   ```

   不要对 reactor 根 POM 执行 `spring-boot:run`；该插件必须在应用模块的运行时依赖 classpath 中启动。

3. 在另一个终端启动前端：

   ```sh
   cd frontend
   npm install
   npm run dev
   ```

4. 使用中文输入酒店需求。示例使用一个库存日期；该数据集没有覆盖连续多晚的同房型库存：

   ```text
   杭州市，2026-11-20 入住，2026-11-21 退房，预算 1000，必须有吹风机，步行到西湖怎么走？
   ```

后端测试：`mvn -f backend/pom.xml test`。前端构建：`cd frontend && npm run build`。测试中的模型和高德服务使用模拟响应，不访问真实线上服务。

`baseline` 模块是不调用模型的规则评分基线：后端从 60 分按固定权重加减，得分限制在 0–100，最多返回三家。权重集中在 `baseline` 模块的 `BaselineWeights`，改权重只改这个文件。公式和运行方式见 [baseline/README.md](baseline/README.md)。页面导航中的 Baseline 使用这条公式完成排序，需求提取、库存筛选和评价匹配仍与推荐页相同。推荐页的排序仍由模型完成。Baseline 会话历史只列出以该公式创建或继续评分的会话，推荐会话历史只列出模型排序会话。

## 数据重新生成

仅在数据工作簿或转换逻辑变更时执行：

```sh
python3 backend/scripts/generate_seed.py
```

生成文件位于 `backend/app/src/main/resources/data.sql`；不要手工编辑生成文件。
