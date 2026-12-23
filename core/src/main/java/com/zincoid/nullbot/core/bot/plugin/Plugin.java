package com.zincoid.nullbot.core.bot.plugin;

import com.zincoid.nullbot.core.bot.cmd.Cmd;
import com.zincoid.nullbot.core.module.ai.tool.Tool;

import java.util.List;

/**
 * 外部插件入口：一个 JAR 提供一个实现，通过 ServiceLoader 加载。
 * <p>External plugin entry point: one implementation per JAR, loaded through ServiceLoader.</p>
 */
public interface Plugin {

    /**
     * 插件唯一标识，用于日志和插件数据目录。
     * <p>Unique plugin id, used for logs and the plugin data directory.</p>
     *
     * @return the plugin id
     */
    String id();

    /**
     * 插件版本，默认读取插件 JAR manifest 的 {@code Implementation-Version}。
     * <p>Plugin version; by default reads {@code Implementation-Version} from the plugin JAR manifest.</p>
     * <p>从 IDE 或 classpath 运行时可能取不到版本，此时返回 {@code dev}；插件也可以覆写此方法。</p>
     * <p>Returns {@code dev} when the version is unavailable on the classpath; plugins may override it.</p>
     *
     * @return the plugin version
     */
    default String version() {
        Package type = getClass().getPackage();
        String version = type == null ? null : type.getImplementationVersion();
        return version == null || version.isBlank() ? "dev" : version;
    }

    /**
     * 插件要求的最低宿主 API 版本。仅在使用高于 2.0 的接口时覆写。
     * <p>Minimum host API version required by the plugin. Override only when using APIs added after 2.0.</p>
     *
     * @return the minimum required API version in {@code major.minor} format
     */
    default String apiVersion() {
        return "2.0";
    }

    /**
     * 插件提供的指令，在 {@link #start(PluginContext)} 之后调用。
     * <p>Commands provided by the plugin, requested after {@link #start(PluginContext)}.</p>
     * <p>不需要指令时返回空列表，插件可以只提供 AI 工具。</p>
     * <p>Return an empty list when the plugin has no commands; a plugin may provide only tools.</p>
     *
     * @return the commands, may be empty
     */
    default List<Cmd> cmds() {
        return List.of();
    }

    /**
     * 插件提供的 AI 工具，在 {@link #start(PluginContext)} 之后调用。
     * <p>AI tools provided by the plugin, requested after {@link #start(PluginContext)}.</p>
     * <p>工具名必须全局唯一。</p>
     * <p>Tool names must be globally unique.</p>
     *
     * @return the tools, may be empty
     */
    default List<Tool> tools() {
        return List.of();
    }

    /**
     * 宿主校验 API 版本后启动插件，随后获取并注册指令和工具。
     * <p>Starts the plugin after API validation and before collecting and registering commands and tools.</p>
     *
     * @param context the host services exposed to the plugin
     */
    default void start(PluginContext context) {
    }

    /**
     * 插件停止，在卸载时调用。
     * <p>Stops the plugin when it is unloaded.</p>
     */
    default void stop() {
    }
}
