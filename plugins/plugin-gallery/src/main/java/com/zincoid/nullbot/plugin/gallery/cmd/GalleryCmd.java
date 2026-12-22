package com.zincoid.nullbot.plugin.gallery.cmd;

import com.zincoid.nullbot.plugin.gallery.service.GalleryResources;
import com.zincoid.nullbot.core.bot.cmd.Cmd;
import com.zincoid.nullbot.core.bot.cmd.CmdArgs;
import com.zincoid.nullbot.core.bot.cmd.CmdContext;
import com.zincoid.nullbot.spi.event.GroupMsgEvent;
import com.zincoid.nullbot.spi.event.PrivateMsgEvent;
import com.zincoid.nullbot.spi.model.MsgContent;
import com.zincoid.nullbot.core.module.i18n.Text;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;

/**
 * 图库随机图片指令基类：从指定分类中随机发送一张图片。
 * <p>Base gallery image command: sends a random image from a category.</p>
 */
@Slf4j
abstract class GalleryCmd implements Cmd {

    private final GalleryResources resources;
    private final String category;

    protected GalleryCmd(GalleryResources resources, String category) {
        this.resources = resources;
        this.category = category;
    }

    // ════ Run ═════════════════════

    @Override
    public void run(CmdContext ctx, GroupMsgEvent event, CmdArgs args) {
        send(ctx);
    }

    @Override
    public void run(CmdContext ctx, PrivateMsgEvent event, CmdArgs args) {
        send(ctx);
    }

    // ════ Send ════════════════════

    private void send(CmdContext ctx) {
        Path resource = resources.random(category);
        if (resource == null)
            throw ctx.info(Text.NO_IMAGES);
        ctx.send(MsgContent.builder().image(resource.toUri().toString()).build());
        log.info("{} image sent: {}", name(), resource);
    }
}
