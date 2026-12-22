# 插件开发指南

本文说明如何为 NullBot 编写外部插件。完整可运行示例见 [`plugins/plugin-hello`](plugins/plugin-hello)；包含服务、缓存、配置与图片渲染的示例见 [`plugins/plugin-gd`](plugins/plugin-gd) 和 [`plugins/plugin-query`](plugins/plugin-query)。

## 目录

- [快速开始](#快速开始)
- [入口与生命周期](#入口与生命周期)
- [版本与兼容](#版本与兼容)
- [宿主服务](#宿主服务)
- [指令与参数](#指令与参数)
- [文案与异常](#文案与异常)
- [AI 工具](#ai-工具)
- [图片渲染](#图片渲染)
- [数据、配置与资源](#数据配置与资源)
- [打包、调试与排错](#打包调试与排错)
- [代码风格与检查清单](#代码风格与检查清单)

## 快速开始

一个插件是一个独立 JAR，包含：

- 一个 `Plugin` 实现，通过 `ServiceLoader` 注册；
- 任意数量的 `Cmd` 指令与可选 AI `Tool`；
- 可选的 JTE 模板、字体和随 JAR 分发的资源。

最小模块结构：

```text
plugins/plugin-demo/
├── README.md                      # 用法与配置说明
├── pom.xml
└── src/main/
    ├── java/com/zincoid/nullbot/plugin/demo/
    │   ├── DemoPlugin.java          # 插件入口
    │   ├── DemoText.java            # 双语文案
    │   ├── DemoException.java
    │   ├── cmd/DemoCmd.java
    │   ├── config/DemoConfig.java   # 可选
    │   └── service/DemoService.java # 可选
    └── resources/
        ├── META-INF/services/com.zincoid.nullbot.core.bot.plugin.Plugin
        └── config.properties        # 可选，默认配置
```

- 根包只放插件入口、文案与可选的插件异常；
- 其余按需分层：`cmd`、`config`、`service`、`model`、`render`、`tool`、`store`（插件自有持久化）；
- 单类插件不必为了结构完整创建空包；每个插件目录附带 `README.md`，根 README 只保留插件索引。

在 `plugins/pom.xml` 的 `<modules>` 中加入 `plugin-demo`，然后声明模块：

```xml
<parent>
    <groupId>com.zincoid.nullbot</groupId>
    <artifactId>plugins</artifactId>
    <version>${revision}</version>
    <relativePath>../pom.xml</relativePath>
</parent>
<artifactId>plugin-demo</artifactId>
```

`revision` 由根 `pom.xml` 的 `<revision>` 属性统一控制，发布时只需修改这一处。

父模块已把 `core` 和 Lombok 设为 `provided`，并提供复制 JAR 到 `workspace/plugins/` 的 `maven-antrun-plugin`。

- 简单插件只需在 `<build><plugins>` 中声明 `maven-antrun-plugin`；
- 使用 JTE 模板时再声明 `jte-maven-plugin`（参考 `plugin-hello/pom.xml`）。

注册文件 `META-INF/services/com.zincoid.nullbot.core.bot.plugin.Plugin` 只写一行实现类全名：

```text
com.zincoid.nullbot.plugin.demo.DemoPlugin
```

一个 JAR 只能有一个 `Plugin` 实现；缺失或多个实现都会加载失败。

## 入口与生命周期

插件入口负责创建服务、组装指令并管理生命周期：

```java
package com.zincoid.nullbot.plugin.demo;

import com.zincoid.nullbot.core.bot.cmd.Cmd;
import com.zincoid.nullbot.core.bot.plugin.Plugin;
import com.zincoid.nullbot.core.bot.plugin.PluginContext;
import com.zincoid.nullbot.plugin.demo.cmd.DemoCmd;
import com.zincoid.nullbot.plugin.demo.service.DemoService;

import java.util.List;

public class DemoPlugin implements Plugin {

    private volatile DemoService service;

    @Override
    public String id() {
        return "demo";
    }

    @Override
    public int apiVersion() {
        return 4; // 1 指令、2 AI 工具、3 渲染、4 properties、5 HTTP、6 文件发送
    }

    @Override
    public List<Cmd> cmds() {
        return List.of(new DemoCmd(service));
    }

    @Override
    public void start(PluginContext context) {
        service = new DemoService(DemoConfig.load(context.properties()));
    }

    @Override
    public void stop() {
        service = null;
    }
}
```

`DemoConfig` 为示例配置类，读取方式见“数据、配置与资源”。

要点：

- `id()` 必须匹配 `[A-Za-z0-9_-]{1,64}`，且全局唯一；
- `start()` 在 `cmds()` / `tools()` 之前调用；
- `stop()` 在停用、重载或卸载时调用，应释放字段与资源；
- `cmds()` / `tools()` 可能被多次调用，应轻量返回新实例，不要在 `cmds()` 里做重初始化；
- 指令通过构造器接收 `PluginContext`、服务等依赖，不直接依赖整个插件实例。

## 版本与兼容

`apiVersion()` 声明插件使用的宿主能力：

| `apiVersion()` | 能力 |
| --- | --- |
| `1`（默认） | 指令 |
| `2` | 指令与 AI 工具 |
| `3` | 指令、AI 工具、图片渲染与插件模板 |
| `4` | 以上能力，以及插件 `properties()` |
| `5` | 以上能力，以及宿主 HTTP `http()` |
| `6` | 以上能力，以及 `BotClient` 群 / 私聊文件发送（`sendGroupFile` / `sendPrivateFile`） |

宿主当前支持 `1`–`6`，超出范围会拒绝加载。只使用指令时无需显式覆写 `apiVersion()`；声明较高版本会包含全部较低版本的能力。

- Maven 模块版本由根 `pom.xml` 的 `<revision>` 属性统一控制，发布时只改这一处。
- `Plugin.version()` 默认读取插件 JAR manifest 的 `Implementation-Version`；Maven 构建会自动写入，内部插件无需手改。从 IDE 或 classpath 运行时可能取不到版本，此时返回 `dev`。
- `apiVersion()` 是宿主兼容版本，不随宿主发布号变化。外部插件可以使用独立版本，升级宿主时只需确认 `apiVersion()` 仍在支持范围内。

## 宿主服务

`PluginContext` 只暴露宿主允许插件使用的服务：

| 方法 | 用途 |
| --- | --- |
| `properties()` | 插件自己的 `config.properties` 配置快照 |
| `dataDir()` | 插件独立数据目录 |
| `users()` / `groups()` | 用户、群记录 |
| `userSettings()` / `groupSettings()` | 用户、群设置 |
| `languages()` | 回复语言服务 |
| `quotes()` | 语录服务 |
| `files()` | 收藏文件记录与磁盘存储（不含聊天附件） |
| `config()` | 宿主配置存储 |
| `inputs()` | 多轮输入等待 |
| `model()` | AI 模型调用 |
| `http()` | 宿主 HTTP 服务（GET / 字节 POST / 单文件上传，超时、重试、代理与大小限制） |
| `renderer()` | SVG/JTE 图片渲染与字体注册 |

`BizType.CHAT` 已移除，聊天附件不通过 `PluginContext` 暴露；引用该常量的插件需要更新并重新编译。

插件配置和缓存文件放在 `dataDir()` 下，不要依赖宿主的内部工作目录。

### HTTP 请求

使用 `PluginContext.http()` 时 `apiVersion()` 至少为 5。`HttpService` 提供同步的 GET、字节 POST 与单文件 multipart 上传；非 2xx 响应不会抛异常，而是通过状态码返回。

```java
HttpService http = context.http();
HttpService.Options options = HttpService.Options.defaults()
        .withRequestTimeout(Duration.ofSeconds(20))
        .withMaxBytes(2 * 1024 * 1024)
        .withHeader("Accept", "application/json");
HttpService.Response response = http.get(url, options);
if (!response.ok()) {
    // 处理 4xx/5xx；response.status() 是状态码
}
String body = response.text();
```

- 默认连接超时 10 秒、请求超时 20 秒、重试 0 次、响应上限 8 MiB、不使用代理。
- `Options` 可设置请求头、超时、重试、响应上限与代理；`withRetries(n)` 只应对幂等请求启用。
- `BotException` 表示网络、URL、代理、参数、响应超限或中断（`Kind.INVALID` / `Kind.EXTERNAL`）。

## 指令与参数

指令实现 `com.zincoid.nullbot.core.bot.cmd.Cmd`，用 `@CmdMapping` 声明名称和别名。第一个名称是指令的规范名称（`Cmd.name()`），控制台插件列表使用该名称。

```java
@Slf4j
@CmdMapping({"Demo", "示例"})
@RequiredArgsConstructor
public class DemoCmd implements Cmd {

    private final DemoService service;

    @Override
    public void run(CmdContext host, GroupMsgEvent event, CmdArgs args) {
        handle(host, args);
    }

    @Override
    public void run(CmdContext host, PrivateMsgEvent event, CmdArgs args) {
        handle(host, args);
    }

    private void handle(CmdContext host, CmdArgs args) {
        String keyword = args.rest("").trim();
        if (keyword.isEmpty())
            throw CmdException.warn(DemoText.MISSING_KEYWORD.of(host.language()));
        String result;
        try {
            result = service.query(keyword);
        } catch (DemoException e) {
            log.warn("Demo query failed: {}", keyword, e);
            throw CmdException.warn(DemoText.QUERY_FAILED.of(host.language()));
        }
        host.send(result);
    }

    @Override
    public String getHelp(Language language) {
        return DemoText.HELP.of(language);
    }
}
```

`Cmd` 为群聊消息、私聊消息分别提供 `run` 重载；未实现的类型默认返回“不支持”的本地化提示。戳一戳触发 AI 后调用指令时，宿主会合成对应的消息事件。常用回调：

| 方法 | 说明 |
| --- | --- |
| `getHelp(Language)` | `指令 -H` 使用的文案 |
| `getAiHelp()` | 供 AI 阅读的英文说明；`isAiCallable()` 为 `true` 时建议覆写 |
| `isAiCallable()` | 是否允许 AI 通过 `call` 工具调用，默认 `false` |
| `getAccess()` | 所需限权，默认 `Access.NORMAL` |

只在指令确实没有副作用、参数可由 AI 安全生成时才开启 `isAiCallable()`。

宿主的群 / 用户“指令”权限总开关对插件指令同样生效，包括关键词触发和 AI `call`（`checkAccess=false`）路径；权限关闭时 `CmdDispatcher` 不会执行指令。事件入口会先懒注册群 / 用户记录，插件不需要自行注册。所有已注册指令（含插件指令）也可以由用户在会话中用 `#指令 -B` / `-U` 禁用或解除，`-B` / `-U` 由宿主处理，不会传给插件。

`CmdArgs` 会自动解析选项，并将其从位置参数中移除：

- `--all`、`-a`：布尔选项；
- `--limit=10`、`-l=10`：带值选项；
- 长选项名至少两个字符，短选项必须是单个字母；不符合形式的参数按位置参数处理；
- 其余参数按原顺序作为位置参数。

`hasOpt` / `getOpt` 的 `name` 必须至少两个字符，`alias` 必须是单个字母，否则抛 `BotException`。

`-H` / `--help`、`-B` / `--ban`、`-U` / `--unban` 由宿主保留，插件指令不要使用这些参数。

```java
boolean all = args.hasOpt("all", "a");
int limit = args.optInt("limit", "l", 10);
String name = args.next("");       // 没有时返回默认值
String rest = args.rest("");       // 其余位置参数，空格连接
```

`CmdContext` 提供：

- `host.send(String)` / `host.send(Text, ...)` / `host.send(MsgContent)`：发送到指令来源会话；
- `host.language()`：当前回复语言；
- `host.client()`：`BotClient` 出站端口；`sendGroupFile(groupId, url, name)` / `sendPrivateFile(userId, url, name)` 发送群 / 私聊文件，需 `apiVersion() >= 6`；
- `host.render(Text, ...)`：渲染 core 文案；
- `host.warn(Text, ...)` / `host.info(Text, ...)`：构造本地化的告警 / 提示异常。

文件发送示例：

```java
if (event instanceof GroupMsgEvent e)
    host.client().sendGroupFile(e.groupId(), url, name);
else
    host.client().sendPrivateFile(event.userId(), url, name);
```

消息内容用 `MsgContent.builder()` 组合：

```java
host.send(MsgContent.builder()
        .at(event.userId())
        .text("结果")
        .imageBase64(png)
        .build());
```

`GroupMsgEvent` / `PrivateMsgEvent` 的 `content()` 提供 `text()`、`atIds()`、`replyId()` 与 `segments()`；处理引用图片、@ 用户时从事件内容读取。

## 文案与异常

用户可见文案放在插件自己的 `XxxText` 枚举中，中文和英文成对维护：

```java
public enum DemoText {
    HELP("用法：Demo <关键词>", "Usage: Demo <keyword>"),
    MISSING_KEYWORD("缺少关键词", "Missing keyword"),
    QUERY_FAILED("查询失败，请稍后重试", "Query failed; try again later");

    private final String zh;
    private final String en;

    DemoText(String zh, String en) {
        this.zh = zh;
        this.en = en;
    }

    public String of(Language language) {
        return language == Language.EN ? en : zh;
    }
}
```

需要格式化参数时，再加一个 `of(Language, Object...)` 重载即可。

异常分层：

- `CmdException.warn(...)`：用户可修正的问题，例如参数错误、缺少输入；
- `CmdException.info(...)`：提示后中止，例如没有数据、已取消；
- `BotException`：宿主能力调用异常，通过 `e.kind()` 区分 `INVALID` / `NOT_FOUND` / `CONFLICT` / `UNAVAILABLE` / `EXTERNAL` / `INTERNAL`；
- 插件自定义 `XxxException`：网络、解析、图片处理等领域边界；
- 插件指令在边界处捕获自定义异常或 `BotException`，记录日志并转换为本地化 `CmdException.warn(...)`。

执行成功的提示直接用 `host.send(...)` 后返回，不要为了发消息抛异常。

不要用宽泛的 `catch (Exception)` 吞掉错误，也不要把插件内部技术异常直接暴露给用户。

## AI 工具

提供 AI 工具时 `apiVersion()` 至少为 `2`，并在 `tools()` 中返回实现：

```java
public class DemoTool implements Tool {

    @Override
    public ToolDefinition definition() {
        return ToolDefinition.builder("demo_greet", "Returns a greeting.")
                .addString("name", "name to greet", true)
                .build();
    }

    @Override
    public ToolRes run(ToolHost host, String args) {
        Args parsed = args == null || args.isBlank()
                ? new Args(null)
                : JsonUtils.parse(args, Args.class);
        String name = parsed.name() == null || parsed.name().isBlank()
                ? "world" : parsed.name();
        return ToolRes.success("Hello, " + name + "!");
    }

    private record Args(String name) {
    }
}
```

工具名必须全局唯一，建议使用 `<插件 ID>_<工具名>`。`ToolHost` 提供 `chatId()` 读取当前会话标识、`finalSent()` 判断本轮是否已发出最终消息，以及向当前会话发送消息、禁言、撤回和执行指令的能力；发送消息时可标记本轮最终消息。失败时返回 `ToolRes.error(...)`。`JsonUtils.parse` 解析失败会抛出 `BotException`，应在工具内捕获并转换为错误结果。工具会随插件停用或重载同步注销。

## 图片渲染

使用渲染能力时 `apiVersion()` 至少为 `3`。`PluginContext.renderer()` 提供：

- `svg(String)`：原始 SVG → PNG；
- `template(String, Map)`：预编译 JTE 模板 → PNG；
- `font(byte[])`：注册 TTF/OTF 字体。

模板放在 `src/main/resources/templates/*.jte`，使用 `ContentType.Plain`：

```text
@param String title

<svg width="720" height="270" xmlns="http://www.w3.org/2000/svg">
    <text x="32" y="64" font-family="JetBrains Maple Mono" font-size="24">${title}</text>
</svg>
```

在 `pom.xml` 中声明 `jte-maven-plugin`（参考 `plugin-hello/pom.xml`），让模板在构建时预编译进 JAR。需要渲染的指令注入 `PluginContext` 后即可使用：

```java
byte[] png = context.renderer().template("demo.jte", Map.of("title", "Demo"));
host.send(MsgContent.builder().imageBase64(png).build());
```

渲染失败会抛出 `BotException`（运行时异常）；指令层应捕获并转换为本地化的 `CmdException.warn(...)`，不要让技术异常直接暴露给用户。

core 提供以下排版工具，避免每个插件重复测量、截断和列对齐：

- `SvgText` / `SvgLine` / `SvgPositionedLine`：文本宽度、截断、居中、转义；
- `SvgTable` / `SvgColumn` / `SvgCell`：表头、列宽、对齐与单元格定位；
- `ImageData`：data URI、WebP/PNG 解码、居中裁剪缩放与 PNG 编码；
- `SvgText.fontSegments`：中英与 emoji 混排分段。

core 内置字体为 JetBrains Maple Mono NF（默认，OFL）与 Noto Emoji（OFL）。插件 JAR 内 `fonts/` 下的 TTF/OTF 会在加载时自动注册，也可调用 `renderer().font(bytes)` 动态注册；`plugin-say` 使用 Noto Serif CJK SC，`plugin-hello` 使用 Bernard MT Condensed（商业字体）。字体注册是 JVM 全局的，插件卸载后不会撤销。

## 数据、配置与资源

`PluginContext.dataDir()` 是宿主为插件创建的独立数据目录，用于 `config.properties`、缓存与用户数据等持久化文件，以及解压后的随包资源。

插件可把默认配置放在 `src/main/resources/config.properties`；宿主会在 `start()` 前自动复制到数据目录，目标已存在时不覆盖。默认配置应使用空密钥/安全占位值。

插件通过 `context.properties()` 读取原始配置，示例见 `plugin-gd/config`、`plugin-query/config` 与 `plugin-hello/config`：

```java
String value = context.properties().get("demo.key", "default");
int limit = context.properties().getInt("demo.limit", 10);
```

- `properties()` 是插件启动时读取的配置快照，修改 `config.properties` 后需要重载插件；
- 它只提供原始属性读取，类型校验与默认值由插件自己的 `XxxConfig` 负责；新增配置项时仍要在代码中保留默认值，避免旧配置文件缺少键。

控制台“插件数据”弹窗的“配置”页可直接编辑 `config.properties`，保存后可按需重载插件；“文件”页保留插件数据文件管理。

随 JAR 分发的图片 / 二进制资源可放在 `src/main/resources/`，启动时解压到数据目录；`plugin-pubg` 是示例。`PluginResources.extract` 以资源文件名为目标文件名，目标已存在时直接返回：

```java
import com.zincoid.nullbot.core.bot.plugin.PluginResources;

import java.nio.file.Path;

Path image = PluginResources.extract(DemoPlugin.class, "/Erangel.png", context.dataDir());
```

只读资源也可以直接从 classpath 读取。插件不应写入 `dataDir()` 之外的路径，也不应依赖宿主的内部工作目录。

### 静态工具

插件可直接使用这些 core 静态工具，不需要通过 `PluginContext`，也不占用 `apiVersion()`：

- `UrlDownloader`：打开 URL 流或下载到文件；
- `PluginResources`：解压插件 JAR 内的资源；
- `AtomicFiles`：原子写入、替换或移动文件；
- `JsonUtils`：JSON 解析；
- `ImageData`、`SvgText`、`SvgTable`：图片处理与 SVG 排版。

有状态、需要权限或配置的能力仍通过 `PluginContext` 使用。

### 下载网络文件

需要把网络文件保存到数据目录时，使用 `UrlDownloader.download(url, target)`：

```java
import com.zincoid.nullbot.core.module.http.UrlDownloader;

Path target = context.dataDir().resolve("cache").resolve("cover.png");
UrlDownloader.download(url, target);
```

下载会流式写入目标文件，先写同目录临时文件再原子替换；目标已存在时覆盖，父目录自动创建，失败时保留原目标。URL 非法、网络错误、非 2xx 与中断都会抛出 `BotException`。

## 打包、调试与排错

构建单个插件：

```bash
./mvnw -q -pl plugins/plugin-demo -am -DskipTests package
```

执行完整 `./mvnw package` 时，声明了 `maven-antrun-plugin` 的插件会把 JAR 复制到 `workspace/plugins/`。启用插件：

```yaml
nullbot:
  plugin:
    enabled: true
    dir: ./workspace/plugins
```

插件也可以在控制台“插件”页上传、启停、重载和删除。目录中的 JAR 会被复制后通过独立类加载器加载，因此升级时可直接替换 JAR 或在控制台重载。

如果插件依赖第三方库：

- `core` 必须保持 `provided`，不要把宿主 API 打进插件 JAR；加载器会拒绝包含 `com/zincoid/nullbot/` 的 JAR；
- 使用 `maven-shade-plugin` 打包第三方依赖；
- 配置 `ServicesResourceTransformer` 合并 `META-INF/services`；
- 排除签名文件 `META-INF/*.SF`、`*.DSA`、`*.RSA` 与 `module-info.class`。

完整配置可参考 `plugins/plugin-gd/pom.xml`。

使用 stdin 适配器可以在不连接 QQ 的情况下验证插件：

```bash
./mvnw -P adapter-stdin package
java -jar launcher/target/launcher-stdin.jar \
  --nullbot.plugin.enabled=true \
  --nullbot.plugin.dir="$PWD/workspace/plugins"
```

输入指令并查看日志，例如 `msg g #Demo -H`；也可以在启动后使用 `#Help -p=demo` 检查插件是否加载、指令是否注册。

常见加载失败原因：

- `META-INF/services/...Plugin` 缺失或写错；
- 一个 JAR 中存在多个 `Plugin` 实现；
- 插件 ID 不合法或与其他插件重复；
- 提供 AI 工具但 `apiVersion()` 小于 `2`；
- `apiVersion()` 超出 `1`–`6`；
- 插件 JAR 包含了宿主类（`com.zincoid.nullbot.*`，`com.zincoid.nullbot.plugin.*` 除外）；
- 第三方依赖没有 shade，运行时出现 `NoClassDefFoundError`。

## 代码风格与检查清单

- Javadoc 使用中文摘要 + 英文 `<p>` 摘要，`@param` 使用英文；
- 较长类用 `══════` 分节，分节顺序为 `Run` → 功能 → `Helpers` → `Cmd`；
- 日志使用平实文案，不加装饰前缀或 `[ClassName]`；
- 用户可见文案放 `XxxText`，不要硬编码中英文；
- 指令、服务、配置通过构造器注入，不使用全局单例；
- 只有需要区分领域错误时才添加插件异常，不必每个插件都有。

提交前检查：

- [ ] `id()`、`version()`、`apiVersion()` 正确
- [ ] 插件 JAR manifest 含 `Implementation-Version`（默认 `version()` 读取）
- [ ] `META-INF/services` 只注册一个 `Plugin`
- [ ] 插件 JAR 未打包 `com/zincoid/nullbot/**`
- [ ] `start()` 创建依赖，`stop()` 清理字段
- [ ] `cmds()` / `tools()` 可重复调用且无重副作用
- [ ] 每个指令有 `getHelp(Language)`，AI 可调用指令有 `getAiHelp()`
- [ ] 用户可见文案走 `XxxText`
- [ ] 网络/解析异常转换为本地化 `CmdException.warn(...)`
- [ ] 使用渲染 / `properties()` / HTTP / 文件发送时，`apiVersion()` 分别 `>= 3` / `4` / `5` / `6`
- [ ] 本地 stdin 适配器验证通过
