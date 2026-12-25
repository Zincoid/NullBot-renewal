package com.zincoid.nullbot.core.console.service;

import com.zincoid.nullbot.core.bot.BotClients;
import com.zincoid.nullbot.core.bot.BotHolder;
import com.zincoid.nullbot.spi.port.BotClient;
import com.zincoid.nullbot.core.module.common.GroupService;
import com.zincoid.nullbot.core.module.common.UserService;
import com.zincoid.nullbot.core.platform.persistence.enums.ChatType;
import com.zincoid.nullbot.core.platform.persistence.po.Group;
import com.zincoid.nullbot.core.platform.persistence.po.User;
import com.zincoid.nullbot.core.platform.util.ChatIds;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 为控制台批量查询群名和用户名，解析会话显示名称。
 * <p>Looks up stored group and user names and resolves chat display names for the console.</p>
 */
@Service
@RequiredArgsConstructor
public class ChatNameService {

    private final GroupService groupService;
    private final UserService userService;
    private final BotHolder botHolder;

    /**
     * 优先使用本地名称，缺失时查询平台，仍不可用时显示 ID。
     * <p>Prefers stored names, then platform names, falling back to IDs.</p>
     *
     * @param chatIds composite chat IDs
     * @return display names keyed by composite chat ID
     */
    public Map<String, String> resolve(List<String> chatIds) {
        if (chatIds.isEmpty()) return Map.of();

        Map<String, String> names = new HashMap<>();
        groupNames(rawIds(chatIds, ChatType.GROUP))
                .forEach((id, name) -> names.put(ChatIds.ofGroup(id), name));
        userNames(rawIds(chatIds, ChatType.PRIVATE))
                .forEach((id, name) -> names.put(ChatIds.ofPrivate(id), name));

        BotClient client = botHolder.getClient();
        for (String chatId : chatIds)
            names.put(chatId, displayName(chatId, names.get(chatId), client));
        return names;
    }

    /**
     * 批量查询本地群名。
     * <p>Looks up stored group names without contacting the platform.</p>
     *
     * @param ids raw group IDs
     * @return non-null names keyed by group ID
     */
    public Map<String, String> groupNames(List<String> ids) {
        if (ids.isEmpty()) return Map.of();
        Map<String, String> names = new HashMap<>();
        for (Group group : groupService.listByIds(ids)) {
            if (group.getName() != null) names.put(group.getId(), group.getName());
        }
        return names;
    }

    /**
     * 批量查询本地用户名。
     * <p>Looks up stored user names without contacting the platform.</p>
     *
     * @param ids raw user IDs
     * @return non-null names keyed by user ID
     */
    public Map<String, String> userNames(List<String> ids) {
        if (ids.isEmpty()) return Map.of();
        Map<String, String> names = new HashMap<>();
        for (User user : userService.listByIds(ids)) {
            if (user.getName() != null) names.put(user.getId(), user.getName());
        }
        return names;
    }

    private static List<String> rawIds(List<String> chatIds, ChatType type) {
        return chatIds.stream()
                .filter(chatId -> ChatIds.type(chatId) == type)
                .map(ChatIds::rawId)
                .filter(id -> !id.isBlank())
                .distinct()
                .toList();
    }

    private static String displayName(String chatId, String stored, BotClient client) {
        String rawId = ChatIds.rawId(chatId);
        if (rawId == null || rawId.isBlank()) return chatId;
        if (stored != null && !stored.isBlank() && !stored.equals(rawId)) return stored;
        if (client == null) return rawId;
        return ChatIds.type(chatId) == ChatType.GROUP
                ? BotClients.groupName(client, rawId)
                : BotClients.userName(client, rawId);
    }
}
