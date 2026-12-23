package com.zincoid.nullbot.core.bot.plugin.loader;

import com.zincoid.nullbot.core.bot.cmd.Cmd;
import com.zincoid.nullbot.core.bot.cmd.CmdRegistry;
import com.zincoid.nullbot.core.bot.plugin.Plugin;
import com.zincoid.nullbot.core.module.ai.tool.Tool;
import com.zincoid.nullbot.core.module.ai.tool.ToolRegistry;
import com.zincoid.nullbot.core.platform.exception.BotException;

import java.util.List;

/**
 * 插件贡献：注册与注销指令和 AI 工具。
 * <p>Plugin contributions: registers and unregisters commands and AI tools.</p>
 *
 * @param cmds  the commands
 * @param tools the AI tools
 */
record PluginContributions(List<Cmd> cmds, List<Tool> tools) {

    PluginContributions {
        cmds = cmds == null ? List.of() : List.copyOf(cmds);
        tools = tools == null ? List.of() : List.copyOf(tools);
    }

    /**
     * 收集插件提供的指令和工具。
     * <p>Collects commands and tools provided by the plugin.</p>
     *
     * @param plugin the plugin instance
     * @return the contributions
     */
    static PluginContributions collect(Plugin plugin) {
        return new PluginContributions(plugin.cmds(), plugin.tools());
    }

    /**
     * 注册指令与工具；工具注册失败时回滚已注册的指令。
     * <p>Registers commands and tools; rolls back registered commands when tool registration fails.</p>
     *
     * @param cmdRegistry  the command registry
     * @param toolRegistry the AI tool registry
     */
    void register(CmdRegistry cmdRegistry, ToolRegistry toolRegistry) {
        if (!cmdRegistry.register(cmds))
            throw BotException.conflict("Command name conflict");
        try {
            if (toolRegistry.register(tools)) return;
        } catch (RuntimeException | Error e) {
            cmdRegistry.unregister(cmds);
            throw e;
        }
        cmdRegistry.unregister(cmds);
        throw BotException.conflict("Tool name conflict");
    }

    /**
     * 注销指令与工具。
     * <p>Unregisters commands and tools.</p>
     *
     * @param cmdRegistry  the command registry
     * @param toolRegistry the AI tool registry
     */
    void unregister(CmdRegistry cmdRegistry, ToolRegistry toolRegistry) {
        cmdRegistry.unregister(cmds);
        toolRegistry.unregister(tools);
    }
}
