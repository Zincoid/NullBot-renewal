package com.zincoid.nullbot.core.bot.aichat;

import com.zincoid.nullbot.spi.model.MsgContent;
import com.zincoid.nullbot.spi.model.MsgSegment;
import com.zincoid.nullbot.core.module.ai.memory.WorkingMemory;
import com.zincoid.nullbot.core.module.ai.message.AiMsg;
import com.zincoid.nullbot.core.module.ai.tool.ToolRes;
import com.zincoid.nullbot.core.platform.persistence.enums.ChatType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 聊天操作：发送与撤回消息、禁言或解除禁言当前群成员，并把助手回复写入会话记忆。
 * <p>Chat actions: sends and recalls messages, mutes or unmutes members of the current group, and stores assistant replies in the chat memory.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatActions {

    private static final String SELF_NAME = "NullBot";
    private static final int MAX_MUTE_MINUTES = 30 * 24 * 60;

    private final WorkingMemory workingMemory;

    // ════ Send ════════════════════

    /**
     * 发送工具构建的消息并返回工具调用结果。
     * <p>Sends a tool-built message and returns the tool result.</p>
     *
     * @param turn      the turn data
     * @param message   the outbound message
     * @param reasoning the reasoning content stored in memory, nullable
     * @return the delivery result
     */
    ToolRes send(ChatTurn turn, MsgContent message, String reasoning) {
        if (message == null || message.segments().stream().allMatch(
                segment -> segment instanceof MsgSegment.Text(String s) && s.isBlank()))
            return ToolRes.error("Missing message content");
        try {
            String messageId = deliver(turn, message, reasoning);
            return ToolRes.success(messageId == null || messageId.isBlank()
                    ? "Message sent"
                    : "Message sent: id=" + messageId);
        } catch (RuntimeException e) {
            log.warn("Message delivery failed: chat={}, cause={}", turn.chatId(), e.getClass().getSimpleName());
            return ToolRes.error("Failed to send message");
        }
    }

    // ════ Deliver ═════════════════

    /**
     * 发送消息并写入会话记忆，用简短说明代替媒体地址和原始数据。
     * <p>Sends the message and stores it in chat memory with short notes in place of media URLs and raw data.</p>
     *
     * @param turn      the turn data
     * @param message   the outbound message
     * @param reasoning the reasoning content stored in memory, nullable
     * @return the platform message id
     */
    String deliver(ChatTurn turn, MsgContent message, String reasoning) {
        String messageId = turn.chatType() == ChatType.GROUP
                ? turn.client().sendGroupMsg(turn.targetId(), message)
                : turn.client().sendPrivateMsg(turn.targetId(), message);
        if (messageId == null || messageId.isBlank()) {
            log.warn("Missing message id after send: chat={}", turn.chatId());
            return messageId;
        }
        try {
            workingMemory.save(turn.chatId(), messageId, turn.event().selfId(), SELF_NAME,
                    AiMsg.assistant(memoryText(message)).withReasoning(reasoning));
        } catch (RuntimeException e) {
            log.warn("Cannot save sent message to memory: chat={}, message={}", turn.chatId(), messageId, e);
        }
        return messageId;
    }

    // ════ Recall ══════════════════

    /**
     * 撤回一条消息。
     * <p>Recalls a message.</p>
     *
     * @param turn      the turn data
     * @param messageId platform message id
     * @return the tool result
     */
    ToolRes recall(ChatTurn turn, String messageId) {
        if (messageId == null || messageId.isBlank())
            return ToolRes.error("Missing message id");
        turn.client().recall(messageId);
        return ToolRes.success("Message recalled: " + messageId);
    }

    // ════ Mute ════════════════════

    /**
     * 禁言或解除禁言当前群的成员。
     * <p>Mutes or unmutes a member of the current group.</p>
     *
     * @param turn    the turn data
     * @param userId  target platform user id
     * @param minutes duration in minutes, 0 to unmute
     * @return the tool result
     */
    ToolRes mute(ChatTurn turn, String userId, int minutes) {
        if (turn.chatType() != ChatType.GROUP)
            return ToolRes.error("Mute is only available in group chats");
        if (userId == null || userId.isBlank())
            return ToolRes.error("Missing user");
        if (userId.equals(turn.event().selfId()))
            return ToolRes.error("Cannot mute the bot");
        if (minutes < 0 || minutes > MAX_MUTE_MINUTES)
            return ToolRes.error("Invalid minutes: " + minutes);
        turn.client().mute(turn.targetId(), userId, minutes * 60);
        return ToolRes.success(minutes == 0
                ? "Unmuted: " + userId
                : "Muted: " + userId + " for " + minutes + " minute(s)");
    }

    // ════ Helpers ═════════════════

    private static String memoryText(MsgContent message) {
        StringBuilder text = new StringBuilder();
        for (MsgSegment segment : message.segments()) {
            switch (segment) {
                case MsgSegment.Text s -> text.append(s.text());
                case MsgSegment.Image _ -> text.append("(sent image)");
                case MsgSegment.Video _ -> text.append("(sent video)");
                case MsgSegment.Voice _ -> text.append("(sent voice)");
                case MsgSegment.At s -> text.append('@').append(s.userId());
                case MsgSegment.Reply s -> text.append("[Reply id=").append(s.messageId()).append(']');
                case MsgSegment.Face s -> text.append("[Face id=").append(s.id()).append(']');
                case MsgSegment.Raw _ -> text.append("[Unsupported]");
            }
        }
        return text.toString();
    }
}
