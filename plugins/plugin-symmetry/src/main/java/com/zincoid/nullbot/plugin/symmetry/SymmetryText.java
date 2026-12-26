package com.zincoid.nullbot.plugin.symmetry;

import com.zincoid.nullbot.core.module.i18n.LocalizedText;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Symmetry 插件文案：中文与英文成对保存。
 * <p>Symmetry plugin texts: Chinese and English stored in pairs.</p>
 */
@Getter
@RequiredArgsConstructor
public enum SymmetryText implements LocalizedText {

    NO_IMAGE_IN_REPLY("引用中没有图片", "No image in the reply"),
    MISSING_SOURCE("缺少图片引用/ID/@用户", "Missing image reply, id, or mention"),
    IMAGE_FAILED("图片处理失败", "Image processing failed"),
    READ_FAILED("无法读取引用消息", "Cannot read the replied message"),
    AVATAR_FAILED("无法获取用户头像", "Cannot fetch the user avatar"),
    NO_AVATAR("该用户没有头像", "The user has no avatar");

    private final String zh;
    private final String en;
}
