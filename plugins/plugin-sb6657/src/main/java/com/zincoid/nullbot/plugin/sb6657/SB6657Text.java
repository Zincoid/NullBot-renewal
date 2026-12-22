package com.zincoid.nullbot.plugin.sb6657;

import com.zincoid.nullbot.core.platform.persistence.enums.Language;

import java.util.Locale;

/**
 * SB6657 插件文案：中文与英文成对保存。
 * <p>SB6657 plugin texts: Chinese and English stored in pairs.</p>
 */
public enum SB6657Text {

    INTERRUPTED("请求被中断", "Request interrupted"),
    REQUEST_FAILED("接口请求失败", "API request failed");

    private final String zh;
    private final String en;

    SB6657Text(String zh, String en) {
        this.zh = zh;
        this.en = en;
    }

    /**
     * 按语言选择文案。
     * <p>Selects the text for the given language.</p>
     *
     * @param language the reply language
     * @return the localized text
     */
    public String of(Language language) {
        return language == Language.EN ? en : zh;
    }

    /**
     * 按语言选择文案并填充参数。
     * <p>Selects the text for the given language and fills its arguments.</p>
     *
     * @param language the reply language
     * @param args     the format arguments
     * @return the localized text
     */
    public String of(Language language, Object... args) {
        return String.format(Locale.ROOT, of(language), args);
    }
}
