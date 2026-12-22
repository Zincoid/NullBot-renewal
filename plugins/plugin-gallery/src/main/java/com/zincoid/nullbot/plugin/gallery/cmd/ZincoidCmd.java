package com.zincoid.nullbot.plugin.gallery.cmd;

import com.zincoid.nullbot.plugin.gallery.service.GalleryResources;
import com.zincoid.nullbot.core.bot.cmd.CmdMapping;
import com.zincoid.nullbot.core.platform.persistence.enums.Access;
import com.zincoid.nullbot.core.platform.persistence.enums.Language;

/**
 * Zincoid 图片指令：从图库插件数据目录的 zincoid 分类中随机发送一张图片。
 * <p>Zincoid command: sends a random image from the zincoid category in the gallery plugin data directory.</p>
 */
@CmdMapping({"Zincoid", "zn", "锌"})
public class ZincoidCmd extends GalleryCmd {

    public ZincoidCmd(GalleryResources resources) {
        super(resources, "zincoid");
    }

    // ════ Cmd ═════════════════════

    @Override
    public Access getAccess() {
        return Access.ADMIN;
    }

    @Override
    public boolean isAiCallable() {
        return true;
    }

    @Override
    public String getHelp(Language language) {
        return language == Language.EN ? """
                Zincoid
                Sends a random Zincoid's photo.
                Usage: Zincoid/zn/锌
                Access: >=2(admin)""" : """
                Zincoid
                随机发送一张 Zincoid 女装照片。
                用法：Zincoid/zn/锌
                权限：>=2(admin)""";
    }

    @Override
    public String getAiHelp() {
        return """
                Zincoid
                Sends a random Zincoid's crossdress photo.
                Usage: Zincoid""";
    }
}
