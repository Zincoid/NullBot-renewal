package com.zincoid.nullbot.bot.spi.event;

/**
 * 群聊消息撤回事件。
 * <p>Group chat message recall event.</p>
 *
 * @param selfId     the bot's id
 * @param groupId    the group id
 * @param userId     the recalled message's author id
 * @param messageId  the recalled message id
 * @param operatorId the id of the user who recalled the message
 */
public record GroupRecallEvent(
        String selfId,
        String groupId,
        String userId,
        String messageId,
        String operatorId
) implements RecallEvent, GroupEvent {
}
