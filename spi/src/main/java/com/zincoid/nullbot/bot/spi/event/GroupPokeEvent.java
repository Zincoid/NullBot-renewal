package com.zincoid.nullbot.bot.spi.event;

/**
 * 群聊戳一戳事件。
 * <p>Group chat poke event.</p>
 *
 * @param selfId   the bot's id
 * @param groupId  the group id
 * @param userId   the poker's id
 * @param targetId the poked user's id
 */
public record GroupPokeEvent(
        String selfId,
        String groupId,
        String userId,
        String targetId
) implements PokeEvent, GroupEvent {
}
