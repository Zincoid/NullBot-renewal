package com.zincoid.nullbot.bot.spi.event;

import com.zincoid.nullbot.bot.spi.model.MsgContent;

/**
 * 群聊消息事件。
 * <p>Group chat message event.</p>
 *
 * @param selfId    the bot's id
 * @param groupId   the group id
 * @param userId    the sender's id
 * @param messageId the message id
 * @param nickname  the sender's nickname
 * @param content   the message content
 * @param at        whether the bot is mentioned
 */
public record GroupMsgEvent(
        String selfId,
        String groupId,
        String userId,
        String messageId,
        String nickname,
        MsgContent content,
        boolean at
) implements MsgEvent, GroupEvent {
}
