package com.zincoid.nullbot.core.bot.aichat;

import com.zincoid.nullbot.core.module.ai.tool.ToolHost;
import com.zincoid.nullbot.core.module.ai.tool.ToolRes;
import com.zincoid.nullbot.spi.model.MsgContent;
import lombok.RequiredArgsConstructor;

/**
 * 聊天工具宿主：把单轮数据与宿主能力适配为插件工具接口。
 * <p>Chat tool host: adapts per-turn data and host capabilities to the plugin tool interface.</p>
 */
@RequiredArgsConstructor
final class ChatToolHost implements ToolHost {

    private final ChatTurn turn;
    private final ChatActions actions;

    private boolean finalSent;
    private String reasoning;

    // ════ ToolHost ════════════════

    @Override
    public String chatId() {
        return turn.chatId();
    }

    @Override
    public boolean finalSent() {
        return finalSent;
    }

    @Override
    public void reasoning(String reasoning) {
        this.reasoning = reasoning;
    }

    @Override
    public ToolRes send(MsgContent content, boolean last) {
        ToolRes res = actions.send(turn, content, reasoning);
        if (last && !res.error()) finalSent = true;
        return res;
    }

    @Override
    public ToolRes mute(String userId, int minutes) {
        return actions.mute(turn, userId, minutes);
    }

    @Override
    public ToolRes recall(String messageId) {
        return actions.recall(turn, messageId);
    }
}
