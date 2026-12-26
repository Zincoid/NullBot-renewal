package com.zincoid.nullbot.plugin.pubg;

import com.zincoid.nullbot.core.module.i18n.LocalizedText;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * PUBG 插件文案：中文与英文成对保存。
 * <p>PUBG plugin texts: Chinese and English stored in pairs.</p>
 */
@Getter
@RequiredArgsConstructor
public enum PubgText implements LocalizedText {

    AVAILABLE_MAPS("可用地图：%s", "Available maps: %s"),
    UNSUPPORTED_MAP("暂不支持该地图：%s", "Unsupported map: %s");

    private final String zh;
    private final String en;
}
