package com.zincoid.nullbot.plugin.pubg.cmd;

import com.zincoid.nullbot.core.bot.cmd.Cmd;
import com.zincoid.nullbot.core.bot.cmd.CmdArgs;
import com.zincoid.nullbot.core.bot.cmd.CmdContext;
import com.zincoid.nullbot.core.bot.cmd.CmdException;
import com.zincoid.nullbot.core.bot.cmd.CmdMapping;
import com.zincoid.nullbot.spi.event.GroupMsgEvent;
import com.zincoid.nullbot.spi.event.PrivateMsgEvent;
import com.zincoid.nullbot.spi.model.MsgContent;
import com.zincoid.nullbot.core.platform.persistence.enums.Language;
import com.zincoid.nullbot.plugin.pubg.PubgText;
import com.zincoid.nullbot.plugin.pubg.service.PubgResources;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;

/**
 * PUBG 指令：按地图名称发送对应的资源地图。
 * <p>PUBG command: sends the resource map matching the given map name.</p>
 */
@Slf4j
@CmdMapping({"PUBG", "吃鸡地图"})
@RequiredArgsConstructor
public class PubgCmd implements Cmd {

    private final PubgResources resources;

    // ════ Run ═════════════════════

    @Override
    public void run(CmdContext ctx, GroupMsgEvent event, CmdArgs args) {
        handle(ctx, args);
    }

    @Override
    public void run(CmdContext ctx, PrivateMsgEvent event, CmdArgs args) {
        handle(ctx, args);
    }

    private void handle(CmdContext ctx, CmdArgs args) {
        String name = args.hasNext() ? args.next().trim() : "";
        if (name.isEmpty()) {
            ctx.send(PubgText.AVAILABLE_MAPS.of(
                    ctx.language(), String.join(" / ", resources.maps().keySet())));
            return;
        }
        Path path = resources.path(name);
        if (path == null)
            throw CmdException.warn(PubgText.UNSUPPORTED_MAP.of(ctx.language(), name));
        ctx.send(MsgContent.builder().image(path.toUri().toString()).build());
        log.info("PUBG map sent: {}", path.getFileName());
    }

    // ════ Cmd ═════════════════════

    @Override
    public String getHelp(Language language) {
        return language == Language.EN ? """
                PUBG
                Sends a PUBG resource map.
                Usage: PUBG <map>
                Maps: 艾伦格/米拉玛/维寒迪/帝斯顿/荣都/泰戈
                Initials: alg/mlm/whd/dsd/rd/tg
                Aliases: 吃鸡地图
                Access: >=0(normal)""" : """
                PUBG
                发送 PUBG 资源地图。
                用法：PUBG <地图>
                地图：艾伦格/米拉玛/维寒迪/帝斯顿/荣都/泰戈
                首字母：alg/mlm/whd/dsd/rd/tg
                别名：吃鸡地图
                权限：>=0(normal)""";
    }
}
