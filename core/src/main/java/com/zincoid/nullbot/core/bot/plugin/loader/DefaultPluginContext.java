package com.zincoid.nullbot.core.bot.plugin.loader;

import com.zincoid.nullbot.core.bot.input.InputManager;
import com.zincoid.nullbot.core.bot.plugin.PluginConfigProperties;
import com.zincoid.nullbot.core.bot.plugin.PluginContext;
import com.zincoid.nullbot.core.module.ai.model.Model;
import com.zincoid.nullbot.core.module.common.GroupService;
import com.zincoid.nullbot.core.module.common.QuoteService;
import com.zincoid.nullbot.core.module.common.UserService;
import com.zincoid.nullbot.core.module.config.ConfigService;
import com.zincoid.nullbot.core.module.file.FileService;
import com.zincoid.nullbot.core.module.http.HttpService;
import com.zincoid.nullbot.core.module.i18n.LanguageService;
import com.zincoid.nullbot.core.module.render.PluginRenderer;
import com.zincoid.nullbot.core.module.setting.GroupSettingService;
import com.zincoid.nullbot.core.module.setting.UserSettingService;

import java.nio.file.Path;

/**
 * {@link PluginContext} 的默认实现，按插件绑定独立数据目录。
 * <p>Default {@link PluginContext} implementation binding one data directory per plugin.</p>
 */
record DefaultPluginContext(
        FileService files,
        ConfigService config,
        InputManager inputs,
        Model model,
        UserService users,
        GroupService groups,
        GroupSettingService groupSettings,
        UserSettingService userSettings,
        QuoteService quotes,
        LanguageService languages,
        HttpService http,
        PluginRenderer renderer,
        PluginConfigProperties properties,
        Path dataDir
) implements PluginContext {
}
