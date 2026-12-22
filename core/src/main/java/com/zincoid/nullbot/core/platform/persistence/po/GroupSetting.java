package com.zincoid.nullbot.core.platform.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zincoid.nullbot.core.platform.persistence.enums.Effort;
import com.zincoid.nullbot.core.platform.persistence.enums.Language;
import com.zincoid.nullbot.core.platform.persistence.enums.LimitScope;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
@TableName("group_setting")
public class GroupSetting {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String groupId;
    private Language language;
    private Boolean joinNoticeEnabled;
    private Boolean leaveNoticeEnabled;
    private Boolean antiRecallEnabled;
    private Boolean limitEnabled;
    private LimitScope limitScope;
    private Integer limitCapacity;
    private Integer limitRefill;
    private Integer limitInterval;
    private String aiPrompt;
    private Effort aiEffort;
    private Boolean aiAutoChatEnabled;
    private Double aiChatFrequency;
    private Boolean aiInjectionGuardEnabled;
    private Boolean aiEpisodicMemoryEnabled;
    private Boolean aiSemanticMemoryEnabled;
}
