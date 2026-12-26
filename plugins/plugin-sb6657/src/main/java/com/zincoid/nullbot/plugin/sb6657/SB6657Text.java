package com.zincoid.nullbot.plugin.sb6657;

import com.zincoid.nullbot.core.module.i18n.LocalizedText;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * SB6657 插件文案：中文与英文成对保存。
 * <p>SB6657 plugin texts: Chinese and English stored in pairs.</p>
 */
@Getter
@RequiredArgsConstructor
public enum SB6657Text implements LocalizedText {

    INTERRUPTED("请求被中断", "Request interrupted"),
    REQUEST_FAILED("接口请求失败", "API request failed");

    private final String zh;
    private final String en;
}
