package com.zincoid.nullbot.core.module.system;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.zincoid.nullbot.core.platform.exception.BotException;
import com.zincoid.nullbot.core.platform.persistence.enums.AiSource;
import com.zincoid.nullbot.core.platform.persistence.enums.ChatType;
import com.zincoid.nullbot.core.platform.persistence.mapper.AiUsageMapper;
import com.zincoid.nullbot.core.platform.persistence.po.AiUsage;
import com.zincoid.nullbot.core.platform.persistence.row.AiUsageSummaryRow;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * {@link AiUsageService} 的默认实现。
 * <p>Default implementation of {@link AiUsageService}.</p>
 */
@Service
public class AiUsageServiceImpl extends ServiceImpl<AiUsageMapper, AiUsage> implements AiUsageService {

    private static final String SYSTEM_USER = "System";

    // ════ Increase ════════════════

    @Override
    public void increase(ChatType chatType, String targetId, String userId, AiSource source,
                         Integer inputTokens, Integer outputTokens) {
        if (chatType == null) throw BotException.invalid("Missing key: chatType");
        if (targetId == null || targetId.isBlank()) throw BotException.invalid("Missing key: targetId");
        if (userId == null || userId.isBlank()) throw BotException.invalid("Missing key: userId");
        if (source == null) throw BotException.invalid("Missing key: source");
        baseMapper.increase(LocalDate.now(), chatType, targetId, userId,
                source, inputTokens, outputTokens);
    }

    @Override
    public void increase(ChatType chatType, String targetId, AiSource source,
                         Integer inputTokens, Integer outputTokens) {
        increase(chatType, targetId, SYSTEM_USER, source, inputTokens, outputTokens);
    }

    // ════ Stats ═══════════════════

    @Override
    public Total total() {
        AiUsageSummaryRow row = baseMapper.total();
        return row == null
                ? new Total(0, 0, 0)
                : new Total(count(row.getTotal()), count(row.getInputTokens()),
                count(row.getOutputTokens()));
    }

    @Override
    public Stats stats(LocalDate start, LocalDate end, int limit) {
        if (start == null || end == null) throw BotException.invalid("Missing key: range");
        if (start.isAfter(end)) throw BotException.invalid("Invalid range: " + start + " > " + end);
        int top = Math.clamp(limit, 1, 50);
        AiUsageSummaryRow summary = baseMapper.summary(start, end);
        List<Daily> daily = baseMapper.daily(start, end).stream()
                .map(row -> new Daily(
                        row.getDay(),
                        count(row.getCount()),
                        count(row.getInputTokens()),
                        count(row.getOutputTokens())))
                .toList();
        List<Rank> triggers = baseMapper.triggers(start, end).stream()
                .map(row -> rank(
                        sourceKey(row.getSource()),
                        row.getCount(),
                        row.getInputTokens(),
                        row.getOutputTokens()))
                .toList();
        List<Rank> topGroups = baseMapper.groups(start, end, top).stream()
                .map(row -> rank(
                        row.getKey(),
                        row.getCount(),
                        row.getInputTokens(),
                        row.getOutputTokens()))
                .toList();
        List<Rank> topUsers = baseMapper.users(start, end, top).stream()
                .map(row -> rank(
                        row.getKey(),
                        row.getCount(),
                        row.getInputTokens(),
                        row.getOutputTokens()))
                .toList();
        long total = summary == null ? 0 : count(summary.getTotal());
        long inputTokens = summary == null ? 0 : count(summary.getInputTokens());
        long outputTokens = summary == null ? 0 : count(summary.getOutputTokens());
        long users = summary == null ? 0 : count(summary.getUsers());
        long groups = summary == null ? 0 : count(summary.getGroups());
        return new Stats(total, inputTokens, outputTokens, users, groups, daily, triggers, topGroups, topUsers);
    }

    // ════ Helpers ═════════════════

    private static Rank rank(String key, Long count, Long inputTokens, Long outputTokens) {
        return new Rank(key, count(count), count(inputTokens), count(outputTokens));
    }

    private static String sourceKey(AiSource source) {
        return source == null ? null : source.getLabel();
    }

    private static long count(Long value) {
        return value == null ? 0 : value;
    }
}
