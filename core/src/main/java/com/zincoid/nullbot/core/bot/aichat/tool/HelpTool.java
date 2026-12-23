package com.zincoid.nullbot.core.bot.aichat.tool;

import com.zincoid.nullbot.core.bot.BotCatalog;
import com.zincoid.nullbot.core.module.ai.tool.Tool;
import com.zincoid.nullbot.core.module.ai.tool.ToolDefinition;
import com.zincoid.nullbot.core.module.ai.tool.ToolHost;
import com.zincoid.nullbot.core.module.ai.tool.ToolRes;
import com.zincoid.nullbot.core.module.i18n.LanguageService;
import com.zincoid.nullbot.core.platform.persistence.enums.ChatType;
import com.zincoid.nullbot.core.platform.persistence.enums.Language;
import com.zincoid.nullbot.core.platform.util.ChatIds;
import com.zincoid.nullbot.core.platform.util.JsonUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 帮助工具，向模型提供内置指令、插件列表、插件指令与指令帮助详情。
 * <p>Provides built-in commands, plugins, plugin commands, and command help details for the model.</p>
 */
@Component
@RequiredArgsConstructor
public class HelpTool implements Tool {

    private final BotCatalog catalog;
    private final LanguageService languageService;

    // ════ Tool ════════════════════

    @Override
    public ToolDefinition definition() {
        return ToolDefinition.builder("help", """
                        Looks up user chat commands; users type these commands in chat.
                        Call without arguments to list built-in commands and loaded plugins.
                        Pass plugin to list the commands of one plugin.
                        Pass command to get the help details of one command.""")
                .addString("plugin", "plugin id from the loaded plugins list")
                .addString("command", "command name or alias")
                .build();
    }

    @Override
    public ToolRes run(ToolHost host, String json) {
        Args args = JsonUtils.parse(json == null || json.isBlank() ? "{}" : json, Args.class);
        String command = clean(args.command());
        if (command != null) return commandHelp(host, command);
        String plugin = clean(args.plugin());
        if (plugin != null) return pluginCommands(plugin);
        return overview();
    }

    // ════ Queries ═════════════════

    private ToolRes overview() {
        return ToolRes.success("Built-in commands: " + names(catalog.builtinCommands())
                + "\nLoaded plugins: " + names(catalog.pluginIds()));
    }

    private ToolRes pluginCommands(String plugin) {
        return catalog.pluginCommands(plugin)
                .map(commands -> ToolRes.success("Commands for " + plugin + ": " + names(commands)))
                .orElseGet(() -> ToolRes.error("Plugin not loaded: " + plugin
                        + ". Loaded plugins: " + names(catalog.pluginIds())));
    }

    private ToolRes commandHelp(ToolHost host, String command) {
        return catalog.commandHelp(command, language(host.chatId()))
                .map(ToolRes::success)
                .orElseGet(() -> ToolRes.error("Command not found: " + command));
    }

    // ════ Helpers ═════════════════

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private Language language(String chatId) {
        return ChatIds.type(chatId) == ChatType.GROUP
                ? languageService.group(ChatIds.rawId(chatId))
                : languageService.defaultLanguage();
    }

    private static String names(List<String> names) {
        return names.isEmpty() ? "none" : String.join(", ", names);
    }

    private record Args(String plugin, String command) {
    }
}
