package com.zincoid.nullbot.core.console.dto;

import com.zincoid.nullbot.core.platform.persistence.enums.Effort;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 用户设置更新请求。
 * <p>Request to update user settings.</p>
 *
 * @param privateAiPrompt                the private-chat AI prompt, blank clears it
 * @param privateAiEffort                the AI reasoning effort
 * @param privateAiInjectionGuardEnabled whether anti prompt injection is enabled
 * @param privateAiEpisodicMemoryEnabled whether episodic memory is enabled
 * @param privateAiSemanticMemoryEnabled whether semantic memory is enabled
 */
public record UserSettingUpdate(@Size(max = 20000, message = "privateAiPrompt must not exceed 20000 characters")
                                String privateAiPrompt,

                                @NotNull(message = "AI effort is required")
                                Effort privateAiEffort,

                                @NotNull(message = "privateAiInjectionGuardEnabled is required")
                                Boolean privateAiInjectionGuardEnabled,

                                @NotNull(message = "privateAiEpisodicMemoryEnabled is required")
                                Boolean privateAiEpisodicMemoryEnabled,

                                @NotNull(message = "privateAiSemanticMemoryEnabled is required")
                                Boolean privateAiSemanticMemoryEnabled) {
}
