package com.zincoid.nullbot.core.bot.aichat;

import com.zincoid.nullbot.core.bot.BotClients;
import com.zincoid.nullbot.core.bot.cmd.CmdDispatcher;
import com.zincoid.nullbot.core.bot.cmd.CmdRequest;
import com.zincoid.nullbot.spi.event.BotEvent;
import com.zincoid.nullbot.spi.event.GroupMsgEvent;
import com.zincoid.nullbot.spi.event.GroupPokeEvent;
import com.zincoid.nullbot.spi.event.MsgEvent;
import com.zincoid.nullbot.spi.event.PokeEvent;
import com.zincoid.nullbot.spi.event.PrivateMsgEvent;
import com.zincoid.nullbot.spi.event.PrivatePokeEvent;
import com.zincoid.nullbot.spi.model.MsgContent;
import com.zincoid.nullbot.core.module.ai.tool.ToolRes;
import com.zincoid.nullbot.core.module.config.Conf;
import com.zincoid.nullbot.core.module.config.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * 聊天指令：在当前会话中执行机器人指令，并把 poke 事件转换为可分发的消息事件。
 * <p>Chat commands: runs bot commands in the current chat and converts poke events into dispatchable message events.</p>
 */
@Component
@RequiredArgsConstructor
public class ChatCmds {

    private final CmdDispatcher cmdDispatcher;
    private final ConfigService configService;

    // ════ Command ═════════════════

    /**
     * 执行机器人指令。
     * <p>Runs a bot command.</p>
     *
     * @param turn   the turn data
     * @param name   command name
     * @param params command parameters
     * @return the tool result
     */
    ToolRes cmd(ChatTurn turn, String name, List<String> params) {
        MsgEvent cmdEvent = cmdEvent(turn);
        if (cmdEvent == null)
            return ToolRes.error("Command not available for this event");
        boolean checkAccess = configService.getBool(Conf.AI_CMD_ACCESS_CHECK);
        cmdDispatcher.dispatch(turn.client(), cmdEvent, new CmdRequest(name, params), checkAccess);
        return ToolRes.success("Command executed: " + name);
    }

    private static MsgEvent cmdEvent(ChatTurn turn) {
        BotEvent event = turn.event();
        if (event instanceof MsgEvent e) return e;
        if (!(event instanceof PokeEvent poke)) return null;
        String messageId = UUID.randomUUID().toString();
        String nickname = BotClients.userName(turn.client(), poke.userId());
        MsgContent content = MsgContent.of("");
        return switch (poke) {
            case GroupPokeEvent e -> new GroupMsgEvent(e.selfId(), e.groupId(), e.userId(),
                    messageId, nickname, content, false);
            case PrivatePokeEvent e -> new PrivateMsgEvent(e.selfId(), e.userId(),
                    messageId, nickname, content, false);
        };
    }
}
