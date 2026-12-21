package com.zincoid.nullbot.bot.spi.port;

import com.zincoid.nullbot.bot.spi.SpiException;
import com.zincoid.nullbot.bot.spi.model.GroupInfo;
import com.zincoid.nullbot.bot.spi.model.MsgContent;
import com.zincoid.nullbot.bot.spi.model.MsgDetail;
import com.zincoid.nullbot.bot.spi.model.UserInfo;

import java.util.List;

/**
 * 出站端口：向业务代码暴露的机器人能力；未实现能力或调用失败统一抛 {@link SpiException}。
 * <p>Outbound port: bot capabilities available to business code; unsupported operations and failures throw {@link SpiException}.</p>
 */
public interface BotClient {

    // ════ Messaging ═══════════════

    /**
     * 发送群聊消息，返回消息 ID。
     * <p>Sends a group message and returns the message id.</p>
     *
     * @param groupId the group id
     * @param content the message content
     * @return the sent message id
     */
    default String sendGroupMsg(String groupId, MsgContent content) {
        throw SpiException.unsupported("sendGroupMsg");
    }

    /**
     * 发送纯文本群聊消息，返回消息 ID。
     * <p>Sends a plain-text group message and returns the message id.</p>
     *
     * @param groupId the group id
     * @param text    the plain text
     * @return the sent message id
     */
    default String sendGroupMsg(String groupId, String text) {
        return sendGroupMsg(groupId, MsgContent.of(text));
    }

    /**
     * 发送私聊消息，返回消息 ID。
     * <p>Sends a private message and returns the message id.</p>
     *
     * @param userId  the user id
     * @param content the message content
     * @return the sent message id
     */
    default String sendPrivateMsg(String userId, MsgContent content) {
        throw SpiException.unsupported("sendPrivateMsg");
    }

    /**
     * 发送纯文本私聊消息，返回消息 ID。
     * <p>Sends a plain-text private message and returns the message id.</p>
     *
     * @param userId the user id
     * @param text   the plain text
     * @return the sent message id
     */
    default String sendPrivateMsg(String userId, String text) {
        return sendPrivateMsg(userId, MsgContent.of(text));
    }

    /**
     * 按 ID 获取消息。
     * <p>Fetches a message by id.</p>
     *
     * @param messageId the message id
     * @return the message detail
     */
    default MsgDetail getMsg(String messageId) {
        throw SpiException.unsupported("getMsg");
    }

    /**
     * 撤回消息。
     * <p>Recalls a message.</p>
     *
     * @param messageId the message id
     */
    default void recall(String messageId) {
        throw SpiException.unsupported("recall");
    }

    // ════ Files ═══════════════════

    /**
     * 发送群文件。
     * <p>Sends a file to a group.</p>
     *
     * @param groupId the group id
     * @param url     the file url
     * @param name    the displayed file name
     */
    default void sendGroupFile(String groupId, String url, String name) {
        throw SpiException.unsupported("sendGroupFile");
    }

    /**
     * 发送私聊文件。
     * <p>Sends a file in a private chat.</p>
     *
     * @param userId the user id
     * @param url    the file url
     * @param name   the displayed file name
     */
    default void sendPrivateFile(String userId, String url, String name) {
        throw SpiException.unsupported("sendPrivateFile");
    }

    // ════ Poke ════════════════════

    /**
     * 群聊戳一戳用户。
     * <p>Pokes a user in a group chat.</p>
     *
     * @param groupId the group id
     * @param userId  the target user id
     */
    default void pokeGroup(String groupId, String userId) {
        throw SpiException.unsupported("pokeGroup");
    }

    /**
     * 私聊戳一戳用户。
     * <p>Pokes a user in a private chat.</p>
     *
     * @param userId the target user id
     */
    default void pokePrivate(String userId) {
        throw SpiException.unsupported("pokePrivate");
    }

    // ════ Mute ════════════════════

    /**
     * 禁言群用户，0 解除禁言。
     * <p>Mutes a group user; zero lifts the mute.</p>
     *
     * @param groupId the group id
     * @param userId  the target user id
     * @param seconds the mute duration in seconds, or zero to unmute
     */
    default void mute(String groupId, String userId, int seconds) {
        throw SpiException.unsupported("mute");
    }

    // ════ Info ════════════════════

    /**
     * 获取当前登录账号信息。
     * <p>Fetches the login account info.</p>
     *
     * @return the login user info
     */
    default UserInfo getLoginInfo() {
        throw SpiException.unsupported("getLoginInfo");
    }

    /**
     * 按 ID 获取用户信息。
     * <p>Fetches user info by id.</p>
     *
     * @param userId the user id
     * @return the user info
     */
    default UserInfo getUserInfo(String userId) {
        throw SpiException.unsupported("getUserInfo");
    }

    /**
     * 按 ID 获取群信息。
     * <p>Fetches group info by id.</p>
     *
     * @param groupId the group id
     * @return the group info
     */
    default GroupInfo getGroupInfo(String groupId) {
        throw SpiException.unsupported("getGroupInfo");
    }

    /**
     * 获取群成员列表。
     * <p>Fetches the group member list.</p>
     *
     * @param groupId the group id
     * @return the member list
     */
    default List<UserInfo> getGroupMembers(String groupId) {
        throw SpiException.unsupported("getGroupMembers");
    }
}
