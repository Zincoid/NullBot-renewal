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

插件入口负责创建服务、组装指令与工具并管理生命周期。下面的 `DemoPlugin` 只提供指令，直接继承 API 2.0 的默认声明。

```java
package com.zincoid.nullbot.plugin.demo;

import com.zincoid.nullbot.core.bot.cmd.Cmd;
import com.zincoid.nullbot.core.bot.plugin.Plugin;
import com.zincoid.nullbot.core.bot.plugin.PluginContext;
import com.zincoid.nullbot.plugin.demo.cmd.DemoCmd;
import com.zincoid.nullbot.plugin.demo.config.DemoConfig;
import com.zincoid.nullbot.plugin.demo.service.DemoService;

import java.util.List;

public class DemoPlugin implements Plugin {

    private volatile DemoService service;

    @Override
    public String id() {
        return "demo";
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
- 宿主通过 `ServiceLoader` 实例化入口，检查 ID 并读取一次 `apiVersion()`。校验通过后调用 `start()`，再获取并注册 `cmds()` 和 `tools()`。
- `stop()` 在停用、重载或卸载时调用，应释放字段与资源；
- `cmds()` / `tools()` 可能被多次调用，应轻量返回新实例，不要在 `cmds()` 里做重初始化；
- 指令通过构造器接收 `PluginContext`、服务等依赖，不直接依赖整个插件实例。

## 版本与兼容

当前宿主支持 **Plugin API 2.0**，包含指令、AI 工具、图片渲染与模板、配置、HTTP 和文件发送等能力。`Plugin` 接口提供以下默认实现，使用这些能力的插件可以直接继承。

```java
default String apiVersion() {
    return "2.0";
}
```

| 运行时查询 | 含义 |
| --- | --- |
| `plugin.apiVersion()` | 插件要求的最低宿主 API 版本。宿主只从此方法读取声明，无需在 `MANIFEST.MF` 中添加 API 字段 |
| `plugin.version()` | 插件自身版本。默认读取 JAR 中的 `Implementation-Version`，缺失时返回 `dev`。仓库插件由 Maven 写入，第三方插件可独立发版 |

API 版本写成 `主版本.次版本`。宿主分别按十进制整数比较两段，要求主版本相同，且插件要求的次版本不高于宿主。当前仅接受 `"2.0"`。宿主的发布号由根 `pom.xml` 的 `revision` 决定，独立于 API 版本。

整个 2.x 系列的默认要求保持 `"2.0"`。将来用到 API 2.1 新增接口时，插件作者需要覆写 `apiVersion()` 并返回 `"2.1"`。这样，支持 API 2.0 的宿主会在启动该插件前提示版本不匹配。

### 迁移旧插件

1. 将入口接口的导入更新为 `com.zincoid.nullbot.core.bot.plugin.Plugin`，同步更新其他宿主类的包名和 `META-INF/services/com.zincoid.nullbot.core.bot.plugin.Plugin` 注册文件。
2. 删除返回整数的 `apiVersion()` 覆写。通用 `call` 工具及 `ToolHost.cmd()` 已移除。若原先允许 AI 调用指令，将模型需要的功能提取为[独立工具](#ai-工具)，在 `tools()` 中注册。
3. `CmdContext` 的 `render`、`warn`、`info` 和文案版 `send` 改为接收 `LocalizedText`。原有传入 `Text` 的源码可以保留，调用这些方法的插件仍需重新编译。自定义文案的接入方式见[文案与异常](#文案与异常)。
4. 使用新版接口重新编译并打包，替换旧 JAR 并保留插件数据目录。宿主不提供旧版兼容层，旧 JAR 可能在查找或实例化入口时就加载失败。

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

通过 `PluginContext.http()` 获取 `HttpService`，可以发起同步 GET、字节 POST 与单文件 multipart 上传。非 2xx 响应通过状态码返回。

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
            throw host.warn(DemoText.MISSING_KEYWORD);
        String result;
        try {
            result = service.query(keyword);
        } catch (DemoException e) {
            log.warn("Demo query failed: {}", keyword, e);
            throw host.warn(DemoText.QUERY_FAILED);
        }
        host.send(DemoText.RESULT, result);
    }

    @Override
    public String getHelp(Language language) {
        return DemoText.HELP.of(language);
    }
}
```

`Cmd` 为群聊消息和私聊消息分别提供 `run` 重载。未实现的类型默认返回“不支持”的本地化提示。

| 方法 | 说明 |
| --- | --- |
| `getHelp(Language)` | `指令 -H` 使用的文案 |
| `getAccess()` | 所需限权，默认 `Access.NORMAL` |

群 / 用户的“指令”开关对插件指令和关键词触发同样生效。事件入口会按需注册群和用户记录。宿主统一处理 `#指令 -B` / `-U` 的禁用和解除操作，插件无需解析这两个参数。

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

以下示例中的 `host` 是指令收到的 `CmdContext`。

- `host.send(String)`、`host.send(LocalizedText, ...)` 和 `host.send(MsgContent)` 将消息发送到指令来源会话。
- `host.language()` 返回当前回复语言。
- `host.client()` 返回 `BotClient` 出站端口，可通过 `sendGroupFile(groupId, url, name)` / `sendPrivateFile(userId, url, name)` 发送群聊或私聊文件。
- `host.render(LocalizedText, ...)` 按当前语言渲染内置或插件文案，返回字符串。
- `host.warn(LocalizedText, ...)` 和 `host.info(LocalizedText, ...)` 分别构造告警和提示异常，调用方用 `throw` 中止指令。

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

用户可见文案放在插件自己的 `XxxText` 枚举中，中文和英文成对维护。枚举实现 `LocalizedText` 后，可以像内置 `Text` 一样直接传给 `CmdContext`。

```java
import com.zincoid.nullbot.core.module.i18n.LocalizedText;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DemoText implements LocalizedText {
    HELP("用法：Demo <关键词>", "Usage: Demo <keyword>"),
    RESULT("查询结果：%s", "Result: %s"),
    MISSING_KEYWORD("缺少关键词", "Missing keyword"),
    QUERY_FAILED("查询失败，请稍后重试", "Query failed; try again later");

    private final String zh;
    private final String en;
}
```

`LocalizedText` 要求提供 `getZh()` 和 `getEn()`。示例用 Lombok 生成这两个方法和构造方法，字段顺序与枚举常量的参数顺序一致，中文在前，英文在后。

调用 `host.send(DemoText.RESULT, result)` 时，`LocalizedText` 默认在语言为 `EN` 时选用英文，否则选用中文。有参数时用 `Locale.ROOT` 格式化，使用 `%%` 输出百分号。无参数时原样返回模板。没有 `CmdContext` 时可以直接调用 `DemoText.HELP.of(language)` 或 `DemoText.RESULT.of(language, result)`。

异常分层：

- `CmdException.warn(...)`：用户可修正的问题，例如参数错误、缺少输入；
- `CmdException.info(...)`：提示后中止，例如没有数据、已取消；
- `BotException`：宿主能力调用异常，通过 `e.kind()` 区分 `INVALID` / `NOT_FOUND` / `CONFLICT` / `UNAVAILABLE` / `EXTERNAL` / `INTERNAL`；
- 插件自定义 `XxxException`：网络、解析、图片处理等领域边界；
- 插件指令在边界处捕获自定义异常或 `BotException`，记录日志并转换为本地化 `CmdException.warn(...)`。

执行成功的提示直接用 `host.send(...)` 后返回，不要为了发消息抛异常。

不要用宽泛的 `catch (Exception)` 吞掉错误，也不要把插件内部技术异常直接暴露给用户。

## AI 工具

宿主只把已注册的 `Tool` 提供给模型。迁移旧插件时，删除 `Cmd` 中的 `isAiCallable()` 和 `getAiHelp()` 覆写，把模型需要的说明和参数放进 `Tool.definition()`，再由 `Plugin.tools()` 返回工具实例。指令和工具可以共享同一个业务服务，各自处理输入和输出。

例如，在 `DemoPlugin` 中注册一个问候工具。

```java
@Override
public List<Tool> tools() {
    return List.of(new DemoTool());
}
```

`DemoTool` 通过 `ToolRes` 将结果交给模型。

```java
public class DemoTool implements Tool {

    @Override
    public ToolDefinition definition() {
        return ToolDefinition.builder("demo_greet", "Returns a greeting.")
                .addString("name", "name to greet", true)
                .build();
    }

    @Override
    public ToolRes run(ToolHost host, String json) {
        try {
            Args args = JsonUtils.parse(json, Args.class);
            if (args == null || args.name() == null || args.name().isBlank())
                return ToolRes.error("Missing name");
            return ToolRes.success("Hello, " + args.name() + "!");
        } catch (BotException e) {
            return ToolRes.error("Invalid greeting arguments");
        }
    }

    private record Args(String name) {
    }
}
```

工具名必须全局唯一。插件停用时宿主注销工具，重载时重新注册。工具定义在注册时缓存，需要实时数据时，在 `run()` 里查询。内置 `help` 就在执行时读取插件列表。

`ToolHost` 提供 `chatId()`、`mute(...)`、`recall(...)` 和 `finalSent()` 等会话能力。工具用 `send(MsgContent content, boolean last)` 向当前会话发送消息。纯文本可用 `MsgContent.of(text)`，组合文字、图片、语音、视频、提及或引用时可用 `MsgContent.builder()`，具体支持情况取决于适配器。

仅在发送成功且 `last` 为 `true` 时，宿主才标记本轮已回复，避免再补发消息。如果还要继续对话，传入 `false`。

例如，插件可以把渲染好的 PNG 与文字一起发到当前会话。

```java
MsgContent message = MsgContent.builder()
        .text("结果")
        .imageBase64(png)
        .build();
return host.send(message, true);
```

本地图片也可以用 `.image(path.toUri().toString())`，前提是发送端能读取该文件，见 [ZincoidTool](plugins/plugin-gallery/src/main/java/com/zincoid/nullbot/plugin/gallery/tool/ZincoidTool.java)。宿主在会话记忆中用类型说明代替媒体地址或 Base64 数据。`ToolRes.images()` 中的图片会传给模型。

工具沿用 AI 对话入口和工具轮次设置，独立于指令权限、开关和 `-B` / `-U` 禁用记录。旧配置 `ai_cmd_access_check` 已停用。即使 `#Zincoid` 仅限管理员，普通用户也可能通过 AI 触发 `zincoid`。处理失败时返回 `ToolRes.error(...)`，避免向模型暴露本地路径或密钥。

## 图片渲染

`PluginContext.renderer()` 提供三项能力。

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

插件可直接调用以下 core 静态工具。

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

执行完整 `./mvnw package` 时，声明了 `maven-antrun-plugin` 的插件会把 JAR 复制到 `workspace/plugins/`。从 `workspace/` 启动时，默认的 `./plugins` 即为该目录。若从仓库根目录启动，可使用以下配置。

```yaml
nullbot:
  plugin:
    enabled: true
    dir: ./workspace/plugins
```

插件也可以在控制台“插件”页上传、启停、重载和删除。目录中的 JAR 会被复制后通过独立类加载器加载，因此升级时可直接替换 JAR 或在控制台重载。

如果插件依赖第三方库：

- `core` 必须保持 `provided`。插件类可以放在 `com.zincoid.nullbot.plugin` 下，宿主的 `core`、`spi` 等类必须排除在插件 JAR 之外。
- 使用 `maven-shade-plugin` 打包第三方依赖；
- 配置 `ServicesResourceTransformer` 合并 `META-INF/services`；
- 排除签名文件 `META-INF/*.SF`、`*.DSA`、`*.RSA` 与 `module-info.class`。

完整配置可参考 `plugins/plugin-gd/pom.xml`。

使用 stdin 适配器可以在不连接 QQ 的情况下验证插件：

```bash
./mvnw -P adapter-stdin package
cd workspace
java -jar ../launcher/target/stdin-launcher.jar
```

启动日志会分别列出插件自身版本、所需 API 版本以及指令和工具数量。看到 `Plugin scanned` 后可输入 `msg g #Demo -H`、`msg g #Help -p=demo` 检查指令。只有通过 AI 对话触发工具，才能验证模型调用和工具返回结果。

常见加载失败原因：

- `META-INF/services/...Plugin` 缺失或写错；
- 一个 JAR 中存在多个 `Plugin` 实现；
- 插件 ID 不合法或与其他插件重复；
- `apiVersion()` 返回 `null`、空白、单个整数或三段发布号等无效值。
- 声明的 API 主版本与宿主不同，或次版本高于宿主支持的版本。
- 旧 JAR 在入口实例化或启动时出现 `ServiceConfigurationError` 或 `LinkageError`。请核对服务注册文件、类名和编译依赖。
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

- [ ] `id()` 唯一，`version()` 与插件发布版本一致，`apiVersion()` 与最低 API 要求一致
- [ ] 插件 JAR manifest 含 `Implementation-Version`（默认 `version()` 读取）
- [ ] `META-INF/services` 只注册一个 `Plugin`
- [ ] 插件 JAR 未打包宿主类
- [ ] `start()` 创建依赖，`stop()` 清理字段
- [ ] `cmds()` / `tools()` 可重复调用且无重副作用
- [ ] 每个指令有 `getHelp(Language)`，供模型使用的功能通过 `tools()` 单独注册
- [ ] 用户可见文案走 `XxxText`
- [ ] 网络/解析异常转换为本地化 `CmdException.warn(...)`
- [ ] 本地 stdin 适配器验证通过
