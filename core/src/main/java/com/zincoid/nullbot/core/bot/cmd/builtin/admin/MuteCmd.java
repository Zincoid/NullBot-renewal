package com.zincoid.nullbot.core.bot.cmd.builtin.admin;

import com.zincoid.nullbot.core.bot.cmd.Cmd;
import com.zincoid.nullbot.core.bot.cmd.CmdArgs;
import com.zincoid.nullbot.core.bot.cmd.CmdContext;
import com.zincoid.nullbot.core.bot.cmd.CmdMapping;
import com.zincoid.nullbot.spi.event.GroupMsgEvent;
import com.zincoid.nullbot.core.module.i18n.Text;
import com.zincoid.nullbot.core.platform.persistence.enums.Access;
import com.zincoid.nullbot.core.platform.persistence.enums.Language;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 禁言指令：禁言当前群的指定成员。
 * <p>Mute command: mutes the specified member in the current group.</p>
 */
@Slf4j
@CmdMapping({"Mute", "禁言"})
@Component
public class MuteCmd implements Cmd {

    private static final int MAX_MUTE_MINUTES = 30 * 24 * 60;

    // ════ Run ═════════════════════

    @Override
    public void run(CmdContext ctx, GroupMsgEvent event, CmdArgs args) {
        String targetId;
        int minutes;
        if (args.size() == 2) {
            targetId = args.get(0);
            minutes = args.getInt(1);
        } else if (args.size() == 1 && event.content().atIds().size() == 1) {
            targetId = event.content().atIds().getFirst();
            minutes = args.getInt(0);
        } else {
            throw ctx.warn(args.isEmpty() ? Text.ARG_MISSING : Text.ARG_MALFORMED);
        }
        if (minutes < 0 || minutes > MAX_MUTE_MINUTES)
            throw ctx.warn(Text.ARG_MALFORMED);
        if (targetId.equals(event.selfId())) return;
        ctx.client().mute(event.groupId(), targetId, minutes * 60);
        log.info("Mute applied: group={}, target={}, minutes={}",
                event.groupId(), targetId, minutes);
    }

    // ════ Cmd ═════════════════════

    @Override
    public Access getAccess() {
        return Access.MANAGER;
    }

    @Override
    public String getHelp(Language language) {
        return language == Language.EN ? """
                Mute
                Mutes a member in the current group.
                Usage: Mute <user id> <minutes>
                Use 0 minutes to unmute.
                Aliases: 禁言
                Access: >=1(manager)""" : """
                Mute
                禁言当前群成员。
                用法：Mute <用户 ID> <分钟数>
                0 分钟解除禁言。
                别名：禁言
                权限：>=1(manager)""";
    }
}
