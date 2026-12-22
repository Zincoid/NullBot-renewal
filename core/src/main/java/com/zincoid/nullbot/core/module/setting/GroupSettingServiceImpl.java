package com.zincoid.nullbot.core.module.setting;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.zincoid.nullbot.core.platform.exception.BotException;
import com.zincoid.nullbot.core.platform.persistence.enums.Effort;
import com.zincoid.nullbot.core.platform.persistence.enums.Language;
import com.zincoid.nullbot.core.platform.persistence.enums.LimitScope;
import com.zincoid.nullbot.core.platform.persistence.mapper.GroupSettingMapper;
import com.zincoid.nullbot.core.platform.persistence.po.GroupSetting;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@link GroupSettingService} 的默认实现。
 * <p>Default implementation of {@link GroupSettingService}.</p>
 */
@Slf4j
@Service
public class GroupSettingServiceImpl extends ServiceImpl<GroupSettingMapper, GroupSetting> implements GroupSettingService {

    private final Map<String, GroupSetting> cache = new ConcurrentHashMap<>();

    // ════ Get ═════════════════════

    @Override
    public GroupSetting get(String groupId) {
        if (groupId == null || groupId.isBlank()) throw BotException.invalid("Missing key: groupId");
        return cache.computeIfAbsent(groupId, this::load).toBuilder().build();
    }

    // ════ Update ══════════════════

    @Override
    public void update(GroupSetting setting) {
        if (setting == null) throw BotException.invalid("Missing key: setting");
        String groupId = setting.getGroupId();
        if (groupId == null || groupId.isBlank()) throw BotException.invalid("Missing key: groupId");
        GroupSetting existing = lambdaQuery().eq(GroupSetting::getGroupId, groupId).one();
        if (existing == null) {
            save(setting);
            log.info("Group setting created: {}", groupId);
        } else {
            setting.setId(existing.getId());
            updateById(setting);
            log.info("Group setting updated: {}", groupId);
        }
        GroupSetting stored = getById(setting.getId());
        if (stored == null) throw BotException.internal("Group setting not found: " + groupId);
        cache.put(groupId, stored);
    }

    // ════ Helpers ═════════════════

    private GroupSetting load(String groupId) {
        GroupSetting setting = lambdaQuery().eq(GroupSetting::getGroupId, groupId).one();
        if (setting != null) return setting;
        setting = GroupSetting.builder()
                .groupId(groupId)
                .language(Language.AUTO)
                .joinNoticeEnabled(false)
                .leaveNoticeEnabled(false)
                .antiRecallEnabled(false)
                .limitEnabled(true)
                .limitScope(LimitScope.USER)
                .limitCapacity(5)
                .limitRefill(2)
                .limitInterval(1)
                .aiEffort(Effort.HIGH)
                .aiAutoChatEnabled(false)
                .aiChatFrequency(0.001)
                .aiInjectionGuardEnabled(true)
                .aiEpisodicMemoryEnabled(false)
                .aiSemanticMemoryEnabled(false)
                .build();
        save(setting);
        log.info("Group setting created: {}", groupId);
        return setting;
    }
}
