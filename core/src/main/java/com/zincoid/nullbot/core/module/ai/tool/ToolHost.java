package com.zincoid.nullbot.core.module.ai.tool;

import com.zincoid.nullbot.spi.model.MsgContent;

/**
 * 工具宿主，提供当前会话内的消息发送、禁言和撤回能力。
 * <p>Provides message delivery, muting and recall in the current chat.</p>
 */
public interface ToolHost {

    /**
     * 当前会话标识。
     * <p>The current chat identifier.</p>
     *
     * @return the composite chat id
     */
    String chatId();

    /**
     * 工具是否已经发出本轮的最终消息。
     * <p>Whether a tool has already sent the final message of the turn.</p>
     *
     * @return true when the final message has been sent
     */
    boolean finalSent();

    /**
     * 记录当前模型响应的推理内容，供宿主记录发出的消息使用。
     * <p>Records the reasoning of the current model response for messages sent by the host.</p>
     *
     * @param reasoning the reasoning content, nullable
     */
    default void reasoning(String reasoning) {
    }

    /**
     * 将工具构建的消息发送到当前会话，可将其标记为本轮最终消息。
     * <p>Sends a message built by the tool to the current chat, optionally completing the turn.</p>
     *
     * @param content the message content
     * @param last    whether a successful send completes the turn
     * @return the delivery result
     */
    ToolRes send(MsgContent content, boolean last);

    /**
     * 禁言或解除禁言当前群的成员。
     * <p>Mutes or unmutes a member of the current group.</p>
     *
     * @param userId  target platform user id
     * @param minutes duration in minutes, 0 to unmute
     * @return the tool result
     */
    ToolRes mute(String userId, int minutes);

    /**
     * 撤回一条消息。
     * <p>Recalls a message.</p>
     *
     * @param messageId platform message id
     * @return the tool result
     */
    ToolRes recall(String messageId);
}
