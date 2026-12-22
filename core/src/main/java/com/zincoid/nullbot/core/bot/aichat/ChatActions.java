package com.zincoid.nullbot.core.bot.aichat;

import com.zincoid.nullbot.spi.model.MsgContent;
import com.zincoid.nullbot.core.module.ai.memory.WorkingMemory;
import com.zincoid.nullbot.core.module.ai.message.AiMsg;
import com.zincoid.nullbot.core.module.ai.tool.ToolRes;
import com.zincoid.nullbot.core.module.file.FileService;
import com.zincoid.nullbot.core.platform.persistence.enums.ChatType;
import com.zincoid.nullbot.core.platform.persistence.po.File;
import com.zincoid.nullbot.core.platform.util.MimeUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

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

    private final FileService fileService;
    private final WorkingMemory workingMemory;

    // ════ Send ════════════════════

    /**
     * 构建并发送消息，可附带收藏文件与引用。
     * <p>Builds and sends a message, optionally with collection files and a quote.</p>
     *
     * @param turn      the turn data
     * @param text      the message text, may be blank when files are present
     * @param fileIds   the collection file ids of media to attach
     * @param replyId   the platform message id to quote, nullable
     * @param reasoning the reasoning content stored in memory, nullable
     * @return the tool result
     */
    ToolRes send(ChatTurn turn, String text, List<Long> fileIds,
                 String replyId, String reasoning) {
        MsgContent.Builder builder = MsgContent.builder();
        String cleaned = ChatText.clean(text);
        List<String> media = new ArrayList<>();
        if (!cleaned.isBlank())
            builder.text(cleaned);
        for (Long id : fileIds) {
            File file = fileService.getById(id);
            if (file == null) continue;
            String kind = attach(builder, file);
            if (kind == null) continue;
            media.add(kind + ", file id=" + id);
        }
        if (cleaned.isBlank() && media.isEmpty())
            return ToolRes.error("No valid media: " + fileIds);
        if (replyId != null && !replyId.isBlank())
            builder.reply(replyId);
        MsgContent message = builder.build();
        String content = annotate(cleaned, media);
        String messageId = deliver(turn, message, content, reasoning);
        return ToolRes.success(messageId == null || messageId.isBlank()
                ? "Message sent"
                : "Message sent: id=" + messageId);
    }

    // ════ Deliver ═════════════════

    /**
     * 发送已构建的消息并写入会话记忆。
     * <p>Sends a built message and stores it in the chat memory.</p>
     *
     * @param turn      the turn data
     * @param message   the outbound message
     * @param content   the text stored in memory
     * @param reasoning the reasoning content stored in memory, nullable
     * @return the platform message id
     */
    String deliver(ChatTurn turn, MsgContent message, String content,
                   String reasoning) {
        String messageId = turn.chatType() == ChatType.GROUP
                ? turn.client().sendGroupMsg(turn.targetId(), message)
                : turn.client().sendPrivateMsg(turn.targetId(), message);
        if (messageId == null || messageId.isBlank()) {
            log.warn("Missing message id after send: chat={}", turn.chatId());
            return messageId;
        }
        workingMemory.save(turn.chatId(), messageId, turn.event().selfId(), SELF_NAME,
                AiMsg.assistant(content).withReasoning(reasoning));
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

    private String attach(MsgContent.Builder builder, File file) {
        String mime = mime(file);
        if (mime == null) return null;
        if (mime.startsWith("image/")) {
            builder.image(fileService.uri(file));
            return "image";
        } else if (mime.startsWith("video/")) {
            builder.video(fileService.uri(file));
            return "video";
        } else if (mime.startsWith("audio/")) {
            builder.voice(fileService.uri(file));
            return "voice";
        } else return null;
    }

    private static String mime(File file) {
        String mime = MimeUtils.mime(file.getStored());
        return mime != null ? mime : MimeUtils.mime(file.getOriginal());
    }

    private static String annotate(String text, List<String> media) {
        if (media.isEmpty()) return text;
        String note = "(sent " + String.join("; ", media) + ")";
        return text.isBlank() ? note : text + " " + note;
    }
}
