# NullBot Renewal

基于 Java 25、Spring Boot 4 和 MyBatis-Plus 的跨平台机器人框架，支持协议适配器和插件扩展，内置 Web 控制台。

当前版本：1.3.0 · [插件开发指南](PLUGIN.md) · [变更日志](CHANGELOG.md)

## 特性

- **适配器解耦**：业务只依赖 `spi` 的事件模型与 `BotClient` / `BotServer` 端口，内置 Shiro（OneBot 11）、QQ 官方机器人与 stdin 三种适配器。
- **指令框架**：可配置前缀、别名、限权、限流、关键词触发、输入等待、帮助、指令禁用与调用统计。
- **AI 对话**：兼容 OpenAI 接口；群聊 @、私聊、戳一戳与自动聊天均可触发，支持群 / 用户级 AI 开关、提示词、推理强度、注入防护、工具调用与三层记忆；调用次数与输入 / 输出词元按日统计。
- **消息能力**：图片 / 视频 / 音频 / 语录收藏与随机发送、入退群通知、防撤回、聊天历史、自动聊天。
- **图片渲染**：JTE 预编译模板配合 JairoSVG 输出 PNG，内置 `Usage`、`Info`、`Help` 图片卡片；插件可复用同一渲染管线并自带字体。
- **Web 控制台**：概览（指令 / AI 调用趋势、词元消耗、触发来源与排行、全量累计）、角色与群设置、指令禁用管理、消息（按群聊 / 私聊查看聊天记录与附件，可主动发送文本、重置会话与预览附件）、记忆（按群聊 / 私聊查看并清理情景摘要与长期事实）、语录、文件、配置、插件、系统信息，以及 SSE 实时日志。
- **外部插件**：JAR 热插拔，支持上传、启停、重载、删除与独立数据目录；插件可注册指令、AI 工具与图片渲染，并使用宿主提供的 HTTP、配置与渲染服务。

## 模块

| 模块 | 说明 |
| --- | --- |
| `spi` | 事件模型与机器人端口 |
| `core` | 指令、消息、AI、控制台、持久化、图片渲染 |
| `adapters` | `adapter-shiro`、`adapter-qq`、`adapter-stdin` |
| `launcher` | Spring Boot 入口与打包 |
| `plugins` | 随仓库分发的外部插件 |

`core` 与 `adapters` 依赖 `spi`；`launcher` 依赖 `core` 与所选适配器；`plugins` 以 `provided` 方式依赖 `core` 与宿主 API。

## 快速开始

需要 JDK 25。在仓库根目录构建，以下示例从 `workspace/` 启动，以便直接加载打包时复制到 `workspace/plugins/` 的插件。已有部署请保留原工作目录，数据库等相对路径会随工作目录变化。

```bash
./mvnw package
cd workspace
java -jar ../launcher/target/shiro-launcher.jar
```

默认使用 SQLite（首次启动自动建表），HTTP 端口随机；启动日志会打印控制台地址与访问令牌：

```text
Console UI: http://localhost:<port>/console/ui?token=<token>
```

在仓库根目录选择构建 profile，启动器生成在 `launcher/target/`。

| 适配器 | 构建 | 产物 |
| --- | --- | --- |
| Shiro（默认） | `./mvnw package` | `shiro-launcher.jar` |
| stdin | `./mvnw -P adapter-stdin package` | `stdin-launcher.jar` |
| QQ 官方 | `./mvnw -P adapter-qq package` | `qq-launcher.jar` |

QQ 官方机器人需要先在 [QQ 开放平台](https://bot.q.qq.com/) 创建机器人并取得 AppID/AppSecret。构建完成后在 `workspace/` 中启动。

```bash
java -jar ../launcher/target/qq-launcher.jar \
  --nullbot.qq.app-id=<AppID> \
  --nullbot.qq.app-secret=<AppSecret>
```

生产环境建议使用 systemd 或 screen 托管进程，并配置数据库、日志与控制台令牌；升级前备份数据库与 `nullbot.file.root`。

## 配置

默认激活 `prod` profile。参考 `application.yaml.template` 在运行目录创建 `application-prod.yaml`，也可使用环境变量（如 `NULLBOT_PORT`、`NULLBOT_CONSOLE_TOKEN`）或 `--nullbot.port=8080` 形式覆盖。

| 键 | 默认值 | 说明 |
| --- | --- | --- |
| `nullbot.port` | `0` | HTTP 端口，`0` 表示随机 |
| `nullbot.console.token` | 空 | 控制台令牌，空则随机生成并打印 |
| `nullbot.docs.enabled` | `false` | OpenAPI 文档开关，开启后访问 `/swagger-ui.html` |
| `nullbot.log.path` / `level.app` / `level.plugin` | `./logs/output.log` / `INFO` / `WARN` | 日志文件、应用与插件日志级别 |
| `nullbot.db.type` | `sqlite` | `sqlite` 或 `mysql` |
| `nullbot.db.sqlite.path` | `./data/sqlite.db` | SQLite 文件 |
| `nullbot.db.mysql.*` | - | MySQL 主机、端口、库名、账号、密码 |
| `nullbot.file.root` | `./files` | 收藏文件与聊天附件的存储根目录 |
| `nullbot.plugin.enabled` / `dir` | `true` / `./plugins` | 外部插件开关与目录 |
| `nullbot.shiro.token` | 空 | Shiro 适配器访问令牌 |
| `nullbot.shiro.server.enable` / `url` | `true` / `/ws` | 反向 WS |
| `nullbot.shiro.client.enable` / `url` | `false` / 空 | 正向 WS，启用时需关闭反向 |
| `nullbot.shiro.client.reconnect-interval` | `5` | 正向 WS 重连间隔（秒） |
| `nullbot.qq.app-id` / `app-secret` | 空 | QQ 官方机器人 AppID 与 AppSecret |
| `nullbot.qq.api-url` | `https://api.bot.qq.com` | QQ 官方 OpenAPI 地址 |
| `nullbot.qq.token-url` | `https://api.bot.qq.com/app/getAppAccessToken` | Access token 获取地址 |
| `nullbot.qq.intents` | `50331648` | 事件订阅位掩码（群聊、C2C 与群成员事件） |
| `nullbot.qq.shard` / `shard-count` | `0` / `1` | WebSocket 分片编号与总数 |
| `nullbot.qq.text-limit` | `1800` | 单条文本 / Markdown 的最大 Unicode code point 数 |

MySQL 需执行 `schema-mysql.sql`；SQLite 首次启动自动建表。

## 适配器

- `adapter-shiro`（默认）：OneBot 11 实现（如 NapCat）通过反向 WS 连接 `/ws`。
- `adapter-qq`：QQ 官方机器人（`bot.q.qq.com`）WebSocket 接入，支持 QQ 群与 C2C 私聊。
- `adapter-stdin`：从标准输入读取事件，用于不连接 QQ 的本地调试。

QQ 官方机器人统一以主动消息发送（不携带 `msg_id`），不会触发被动回复的自动 @；群聊 @ 用户使用 Markdown 提及，C2C 不支持提及。默认订阅群成员进出事件（`1 << 24`）；如果机器人没有该事件权限，网关会拒绝连接，适配器会自动移除群成员事件位重连，默认即退回 `33554432`，只保留群聊与 C2C。群消息权限、历史消息、成员信息与通知事件受开放平台限制，媒体格式与大小也有约束。群与用户 ID 使用平台 openid，不是 QQ 号；文本包含 URL 时需在开放平台配置白名单。

## 指令

默认前缀为 `#`，可通过 `#Config cmd_prefix <值>` 或控制台修改。`#Help`（别名 `#帮助`）以图片列出全部内置指令与已加载插件；`#Help -p=<插件>` 查看指定插件；在指令参数首位加 `-H` / `--help`（如 `#Say -H`）查看该指令详情。

### 内置指令

| 类别 | 指令 | 说明 |
| --- | --- | --- |
| 系统 | `#Echo`、`#Help`、`#Usage`、`#Info` | 回显文本、帮助卡片、个人调用统计、系统信息 |
| 内容 | `#Save`、`#Get`、`#Delete`、`#Image`、`#Audio`、`#Video`、`#Quote` | 保存、获取、删除、随机发送收藏媒体与语录 |
| 管理 | `#Config`、`#Setting`、`#History`、`#Recall` | 宿主配置、群设置、聊天历史、撤回消息 |
| AI | `#Prompt` | 查看 / 设置 / 重置私聊专属提示词 |

`#Save` 自动识别被引用消息中的视频、图片、音频或语录，识别顺序为视频 > 图片 > 音频 > 语录；`#Get <类型> <ID>` / `#Delete <类型> <ID>` 按类型获取或删除收藏，类型可选 `img` / `aud` / `vid` / `quot`；`#Image` / `#Audio` / `#Video` / `#Quote` 随机发送对应收藏。

`#Setting` 用于查看或修改当前群的提示语言、通知、限速、防撤回、AI 与记忆设置；`#History` 查看或清空当前会话历史；`#Recall` 撤回被引用的消息；`#Prompt` 仅在私聊可用，设置或重置会清空当前私聊历史。`#Usage`、`#Info`、`#Help` 输出图片卡片；完整指令列表见 `#Help`，各指令的别名与限权见 `#指令 -H`。

### 功能权限

控制台“角色”页可分别开关群和用户的“指令 / AI 对话”权限：

- 群默认开启指令与 AI，用户私聊默认关闭。关闭群指令会停用普通指令和关键词指令。关闭群 AI 会停用 @、戳一戳和自动聊天触发的 AI 对话。
- 群指令关闭后包括 `#Setting` 在内的群内指令都会停止，只能在控制台重新开启；
- `BANNED` 用户的所有事件会在事件入口直接丢弃；`RESTRICTED` 用户在 AI 开关开启时可以对话。

### 插件指令

插件需启用并成功加载后才会注册指令；各插件的详细用法与配置见插件目录下的 README：

| 插件 | 指令 | 说明 |
| --- | --- | --- |
| [`hello`](plugins/plugin-hello/README.md) | `#Hello`（别名 `#你好`） | 入门示例 |
| [`gallery`](plugins/plugin-gallery/README.md) | `#Anime`（别名 `#二次元`）、`#Zincoid`（别名 `#zn`、`#锌`） | 图库随机图片 |
| [`game`](plugins/plugin-game/README.md) | `#Wife`（别名 `#今日老婆`）、`#Guess`（别名 `#猜`）、`#Quiz`（别名 `#问答`） | 猜图、问答与今日老婆 |
| [`say`](plugins/plugin-say/README.md) | `#Say`（别名 `#说`；支持 `@用户`、用户 ID、`--id=<语录ID>`） | 语录图片卡片 |
| [`gd`](plugins/plugin-gd/README.md) | `#GD`（别名 `#几何冲刺`）、`#GDDL` | Geometry Dash 关卡与 B20 |
| [`pubg`](plugins/plugin-pubg/README.md) | `#PUBG`（别名 `#吃鸡地图`） | PUBG 地图 |
| [`query`](plugins/plugin-query/README.md) | `#AA`（别名 `#模型查询`）、`#PRTS`（别名 `#PRTS查询`）、`#Trace`（别名 `#图溯源`、`#溯源`） | 模型排行、PRTS 与图片溯源 |
| [`sb6657`](plugins/plugin-sb6657/README.md) | `#SB6657`（别名 `#6657`、`#玩机器`、`#玩机器烂梗`） | 随机烂梗 |
| [`symmetry`](plugins/plugin-symmetry/README.md) | `#Symmetry`（别名 `#图像对称`、`#对称`） | 图像对称 |

### 指令禁用

直接使用 `#指令 -B` 可在当前会话禁用该指令，`#指令 -U` 解除：

- 群聊：`#Guess -B` 禁用整群，`#Guess -B @用户` 或 `--user=<用户ID>` 只禁用该用户；私聊必须指定 `--user`（管理员，且已开启私聊指令权限）；
- 限时：加 `--temp=30m`（支持 `m`、`h`、`d`），不填为永久；
- 解除：`#Guess -U` 解除整群，`#Guess -U @用户` 或 `--user=<用户ID>` 解除个人；被禁用时会提示剩余时间，群规则与私聊规则互不影响。

控制台“角色”页的群设置与用户设置也可以查看、添加和解除这些规则。

`-B` / `-U` 是宿主保留参数，插件指令不要使用。

## AI 对话

群聊 @机器人、私聊消息、戳一戳（适配器支持时）和自动聊天可以触发 AI 对话；群聊 @ 时优先匹配指令，未命中指令才进入 AI。AI 不经过指令链，群 AI 使用群功能限速，私聊 AI 暂不限速。指向机器人的戳一戳会写入会话历史（即使 AI 关闭或触发被限速），可用 `#History` 查看。

AI 可通过 `read` 获取聊天附件的 id，并用 `view` 的 `attachment` 参数查看。`send` 与 `view` 的 `file` 用于收藏文件，`search` 不包含聊天附件。内置工具还包括 `help`、`memory`、`web`、`mute` 与 `recall`。`send` 可在一次触发内多次发送，并用 `last` 标记最终消息。

AI 只能调用已注册的工具。`help` 向模型返回内置指令和当前已加载的插件列表，传入 `plugin` 可查询指定插件的指令，传入 `command` 可查询指令的帮助详情（内置指令与插件指令均可，按当前会话语言返回）。手动发送 `#Help` 仍会收到帮助卡片。

**指令权限和禁用规则只作用于指令。** 启用 AI 工具并加载图库插件后，普通用户也可能通过 AI 触发 `zincoid` 向当前会话发图，即使 `#Zincoid` 已禁用。手动使用 `#Zincoid` 仍需管理员权限。工具调用沿用 AI 入口的限速和用量统计，不消耗指令限额，也不计入指令排行。

AI 的记忆分三层：

- **消息窗口**：`message` 表保留配置窗口内的消息，每条消息有未读 / 已读 / 已压缩三种状态，模型只读取未压缩的消息并标记为已读。
- **情景记忆**：开启时，消息超过窗口后从最旧开始修剪，遇到已读消息停止，并把最老的一半已读消息异步压缩为一条滚动摘要；摘要以 `[Episodic memory]` 注入后续对话，压缩调用以 `compact` 来源计入 `ai_usage`。
- **长期记忆**：通过 `memory` 工具增删查长期事实，事实以 `[Semantic memory]` 注入后续对话。

情景摘要与长期事实都以笔记形式注入，不是逐字历史。控制台“记忆”页可按群聊 / 私聊查看并删除情景摘要与长期事实，摘要与事实展示创建至更新时间区间；清空聊天历史不会删除已有记忆。群设置与用户设置可分别开启情景记忆与长期记忆（默认关闭）：关闭后不注入对应记忆，情景记忆同时停止压缩并允许窗口修剪删除已读消息，长期记忆不再提供 `memory` 工具；重新开启后恢复注入与压缩，已有记忆保留。

AI 是否可用由“角色”页的群 / 用户“AI 对话”开关决定：群默认开启，私聊默认关闭。群设置中可开启自动聊天并调整触发概率。

AI 调用与输入 / 输出词元按日记录在 `ai_usage`，控制台“概览”的 AI 子页展示调用与词元趋势、触发来源和群 / 用户排行；“累计”子页汇总全量调用与词元。私聊可用 `#Prompt`（需开启私聊指令权限）查看、设置或重置专属提示词。

## 插件

插件实现 `com.zincoid.nullbot.core.bot.plugin.Plugin`，每个 JAR 在 `META-INF/services/com.zincoid.nullbot.core.bot.plugin.Plugin` 中注册一个入口。通过 `cmds()` 提供用户指令，通过 `tools()` 提供模型可调用的工具。

当前开发分支使用 **Plugin API 2.0**。`Plugin.apiVersion()` 默认返回 `"2.0"`，表示插件要求的最低 API 版本。`Plugin.version()` 返回插件自身版本。旧版插件需按[迁移说明](PLUGIN.md#迁移旧插件)适配并重新打包。

- 开发指南：[PLUGIN.md](PLUGIN.md)
- 入门示例：[`plugins/plugin-hello`](plugins/plugin-hello)
- 完整示例：[`plugins/plugin-gd`](plugins/plugin-gd)、[`plugins/plugin-query`](plugins/plugin-query)
- 各插件的详细用法与配置：见上方插件表或插件目录下的 README

插件默认启用；将 JAR 放入 `nullbot.plugin.dir`（默认 `./plugins`），或在控制台“插件”页上传，成功加载后才会注册指令。执行 `./mvnw package` 后，声明了复制步骤的插件 JAR 会进入 `workspace/plugins/`。控制台“插件数据”弹窗分为“配置”和“文件”两页：配置页编辑 `config.properties` 并可保存后重载插件，文件页管理插件数据文件。插件配置、缓存与随包资源解压文件应放在插件自己的数据目录中。

## 许可

[AGPL-3.0](LICENSE) © Zincoid
