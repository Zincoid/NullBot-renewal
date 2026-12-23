package com.zincoid.nullbot.core.console.dto;

import com.zincoid.nullbot.core.bot.plugin.loader.PluginStatus;

import java.util.List;

/**
 * 控制台插件视图。
 * <p>Console view of a plugin.</p>
 *
 * @param jar        the plugin jar filename
 * @param id         the plugin id from the loaded instance or persisted mapping, null when unknown
 * @param version    the plugin version, null when not loaded
 * @param apiVersion the minimum API version required by the plugin, null when not loaded
 * @param cmds       the canonical command names
 * @param tools      the registered AI tool names
 * @param state      the load state
 * @param error      the load failure message, null unless failed
 */
public record PluginView(
        String jar,
        String id,
        String version,
        String apiVersion,
        List<String> cmds,
        List<String> tools,
        String state,
        String error
) {

    public PluginView {
        cmds = cmds == null ? List.of() : List.copyOf(cmds);
        tools = tools == null ? List.of() : List.copyOf(tools);
    }

    /**
     * 从插件状态构建控制台视图。
     * <p>Builds the console view from a plugin status.</p>
     *
     * @param status the plugin status
     * @return the console view
     */
    public static PluginView of(PluginStatus status) {
        return new PluginView(status.jar(), status.id(), status.version(), status.apiVersion(),
                status.cmds(), status.tools(), status.state().name(), status.error());
    }
}
