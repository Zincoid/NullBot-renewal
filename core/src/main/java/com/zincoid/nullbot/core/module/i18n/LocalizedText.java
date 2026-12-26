package com.zincoid.nullbot.core.module.i18n;

import com.zincoid.nullbot.core.platform.persistence.enums.Language;

import java.util.Locale;

/**
 * 内置指令和插件共用的本地化文案。
 * <p>Localized text shared by built-in commands and plugins.</p>
 */
public interface LocalizedText {

    /**
     * 获取中文模板。
     * <p>Returns the Chinese template.</p>
     */
    String getZh();

    /**
     * 获取英文模板。
     * <p>Returns the English template.</p>
     */
    String getEn();

    /**
     * 按语言选择文案模板。
     * <p>Selects the text template for the given language.</p>
     *
     * @param language the reply language
     * @return the localized template
     */
    default String of(Language language) {
        return language == Language.EN ? getEn() : getZh();
    }

    /**
     * 按语言渲染文案，无参数时原样返回模板。
     * <p>Formats the localized text or returns the template unchanged when no arguments are supplied.</p>
     *
     * @param language the reply language
     * @param args     the format arguments
     * @return the rendered text
     */
    default String of(Language language, Object... args) {
        String template = of(language);
        return args == null || args.length == 0
                ? template
                : String.format(Locale.ROOT, template, args);
    }
}
