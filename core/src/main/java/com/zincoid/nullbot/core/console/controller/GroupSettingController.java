package com.zincoid.nullbot.core.console.controller;

import com.zincoid.nullbot.core.console.dto.GroupSettingUpdate;
import com.zincoid.nullbot.core.console.dto.GroupSettingView;
import com.zincoid.nullbot.core.console.util.ConsoleValidation;
import com.zincoid.nullbot.core.module.setting.GroupRateLimiter;
import com.zincoid.nullbot.core.module.setting.GroupSettingService;
import com.zincoid.nullbot.core.platform.persistence.po.GroupSetting;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 控制台群设置接口：读取与更新单个群的设置。
 * <p>Console group setting API: reads and updates the settings of one group.</p>
 */
@RestController
@RequestMapping("/console/groups/{groupId}/setting")
@SecurityRequirement(name = "console-token")
@RequiredArgsConstructor
public class GroupSettingController {

    private final GroupSettingService groupSettingService;
    private final GroupRateLimiter groupRateLimiter;

    // ════ Query ═══════════════════

    /**
     * 读取群设置，缺失时创建默认设置。
     * <p>Returns the group settings, creating the default row when absent.</p>
     *
     * @param groupId platform group id
     * @return the group settings
     */
    @GetMapping
    public GroupSettingView get(@PathVariable String groupId) {
        return GroupSettingView.of(groupSettingService.get(
                ConsoleValidation.required(groupId, 64, "groupId")));
    }

    // ════ Update ══════════════════

    /**
     * 全量更新群设置。
     * <p>Fully updates the group settings.</p>
     *
     * @param groupId platform group id
     * @param body    the new settings
     * @return the updated settings
     */
    @PutMapping
    public GroupSettingView update(@PathVariable String groupId,
                                   @Valid @RequestBody GroupSettingUpdate body) {
        String id = ConsoleValidation.required(groupId, 64, "groupId");
        String prompt = body.aiPrompt() == null ? "" : body.aiPrompt().trim();
        GroupSetting setting = GroupSetting.builder()
                .groupId(id)
                .language(body.language())
                .joinNoticeEnabled(body.joinNoticeEnabled())
                .leaveNoticeEnabled(body.leaveNoticeEnabled())
                .antiRecallEnabled(body.antiRecallEnabled())
                .limitEnabled(body.limitEnabled())
                .limitScope(body.limitScope())
                .limitCapacity(body.limitCapacity())
                .limitRefill(body.limitRefill())
                .limitInterval(body.limitInterval())
                .aiPrompt(prompt)
                .aiEffort(body.aiEffort())
                .aiAutoChatEnabled(body.aiAutoChatEnabled())
                .aiChatFrequency(body.aiChatFrequency())
                .aiInjectionGuardEnabled(body.aiInjectionGuardEnabled())
                .aiEpisodicMemoryEnabled(body.aiEpisodicMemoryEnabled())
                .aiSemanticMemoryEnabled(body.aiSemanticMemoryEnabled())
                .build();
        groupSettingService.update(setting);
        groupRateLimiter.reset(id);
        return GroupSettingView.of(groupSettingService.get(id));
    }
}
