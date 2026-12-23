package com.zincoid.nullbot.core.bot;

import com.zincoid.nullbot.core.bot.cmd.CmdRegistry;
import com.zincoid.nullbot.core.bot.plugin.loader.PluginLoader;
import com.zincoid.nullbot.core.bot.plugin.loader.PluginStatus;
import com.zincoid.nullbot.core.platform.persistence.enums.Language;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * 机器人指令与插件目录，提供统一的只读查询入口。
 * <p>Catalog of bot commands and plugins, providing a unified read-only lookup entry point.</p>
 */
@Component
@RequiredArgsConstructor
public class BotCatalog {

    private final ObjectProvider<CmdRegistry> registry;
    private final ObjectProvider<PluginLoader> loader;

    /**
     * 返回启动时注册的内置指令名，忽略大小写按字母排序，不含插件指令。
     * <p>Returns the built-in command names registered at startup, sorted case-insensitively and excluding plugin commands.</p>
     *
     * @return the built-in command names
     */
    public List<String> builtinCommands() {
        return registry.getObject().getBuiltinNames();
    }

    /**
     * 查询插件的指令名，区分未加载和已加载但没有指令的插件。
     * <p>Looks up a plugin's commands, distinguishing an unloaded plugin from one with no commands.</p>
     *
     * @param id the plugin id
     * @return the sorted command names, or an empty optional if the plugin is not loaded
     */
    public Optional<List<String>> pluginCommands(String id) {
        return loader.getObject().loaded().stream()
                .filter(plugin -> plugin.id().equals(id))
                .findFirst()
                .map(plugin -> plugin.cmds().stream()
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .toList());
    }

    /**
     * 按名称或别名查询内置指令或插件指令的帮助文本。
     * <p>Looks up localized help for a built-in or plugin command by name or alias.</p>
     *
     * @param name     the command name or alias
     * @param language the language of the help text
     * @return the help text, or an empty optional if the command is not registered
     */
    public Optional<String> commandHelp(String name, Language language) {
        return Optional.ofNullable(registry.getObject().get(name))
                .map(cmd -> cmd.getHelp(language));
    }

    /**
     * 列出已加载插件的 ID，按 ID 排序。
     * <p>Lists the ids of loaded plugins, sorted by id.</p>
     *
     * @return the loaded plugin ids
     */
    public List<String> pluginIds() {
        return loader.getObject().loaded().stream()
                .map(PluginStatus::id)
                .toList();
    }
}
