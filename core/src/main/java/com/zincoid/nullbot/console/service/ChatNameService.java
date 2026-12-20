package com.zincoid.nullbot.console.service;

import com.zincoid.nullbot.bot.BotClients;
import com.zincoid.nullbot.bot.BotException;
import com.zincoid.nullbot.bot.BotHolder;
import com.zincoid.nullbot.bot.spi.port.BotClient;
import com.zincoid.nullbot.module.common.GroupService;
import com.zincoid.nullbot.module.common.UserService;
import com.zincoid.nullbot.platform.persistence.enums.ChatType;
import com.zincoid.nullbot.platform.persistence.po.Group;
import com.zincoid.nullbot.platform.persistence.po.User;
import com.zincoid.nullbot.platform.util.ChatIds;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 为控制台的消息和记忆列表批量解析会话名称。
 * <p>Resolves chat names for the console's message and memory lists.</p>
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
        List<String> groupIds = rawIds(chatIds, ChatType.GROUP);
        if (!groupIds.isEmpty()) {
            for (Group group : groupService.listByIds(groupIds))
                names.put(ChatIds.ofGroup(group.getId()), group.getName());
        }
        List<String> userIds = rawIds(chatIds, ChatType.PRIVATE);
        if (!userIds.isEmpty()) {
            for (User user : userService.listByIds(userIds))
                names.put(ChatIds.ofPrivate(user.getId()), user.getName());
        }

        BotClient client = clientOrNull();
        for (String chatId : chatIds)
            names.put(chatId, displayName(chatId, names.get(chatId), client));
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

    private BotClient clientOrNull() {
        try {
            return botHolder.getClient();
        } catch (BotException e) {
            return null;
        }
    }
}
