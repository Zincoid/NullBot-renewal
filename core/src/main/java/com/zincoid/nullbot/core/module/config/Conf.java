package com.zincoid.nullbot.core.module.config;

import com.zincoid.nullbot.core.platform.exception.BotException;
import lombok.Getter;

/**
 * 配置键字典：数据库值优先，条目缺失时回退默认值。
 * <p>Configuration key dictionary: the database value wins; the default value is the fallback when the entry is missing.</p>
 */
@Getter
public enum Conf {

    CMD_PREFIX("cmd_prefix", "#", "Command prefix"),
    DEFAULT_LANGUAGE("default_language", "zh", "Default reply language (zh/en)"),
    MESSAGE_HISTORY_MAX_LENGTH("message_history_max_length", "64", "Chat history window length"),
    AI_PROVIDER_API_URL("ai_provider_api_url", "", "OpenAI-compatible API base URL"),
    AI_PROVIDER_API_KEY("ai_provider_api_key", "", "OpenAI-compatible API key", true),
    AI_PROVIDER_MODEL("ai_provider_model", "", "Model name"),
    AI_CHAT_MAX_TOKENS("ai_chat_max_tokens", "1024", "Max output tokens per AI chat request"),
    AI_CHAT_MAX_TOOL_CALLS("ai_chat_max_tool_calls", "5", "Max tool call rounds per AI chat request"),
    AI_COMPACT_OUTPUT_MAX_TOKENS("ai_compact_output_max_tokens", "2048", "Max output tokens for episodic compaction"),
    AI_COMPACT_INPUT_MAX_LENGTH("ai_compact_input_max_length", "4096", "Max new-message characters for one episodic compaction"),
    AI_DEFAULT_PROMPT("ai_default_prompt", "You are a helpful assistant.", "Default chat system prompt"),
    AI_CMD_ACCESS_CHECK("ai_cmd_access_check", "false", "Check access for AI-invoked commands");

    private final String key;
    private final String defaultValue;
    private final String description;
    private final boolean secret;

    Conf(String key, String defaultValue, String description) {
        this(key, defaultValue, description, false);
    }

    Conf(String key, String defaultValue, String description, boolean secret) {
        this.key = key;
        this.defaultValue = defaultValue;
        this.description = description;
        this.secret = secret;
    }

    String normalize(String value) {
        if (value == null) return null;
        switch (this) {
            case DEFAULT_LANGUAGE -> {
                return requireEnum(value, "zh", "en");
            }
            case AI_CMD_ACCESS_CHECK -> {
                return Boolean.toString(parseBoolean(value));
            }
            case AI_CHAT_MAX_TOOL_CALLS -> requireAtLeast(parseInt(value), 0);
            case MESSAGE_HISTORY_MAX_LENGTH,
                 AI_CHAT_MAX_TOKENS,
                 AI_COMPACT_OUTPUT_MAX_TOKENS,
                 AI_COMPACT_INPUT_MAX_LENGTH -> requireAtLeast(parseInt(value), 1);
        }
        return value;
    }

    int parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw BotException.invalid(key + " must be an integer", e);
        }
    }

    boolean parseBoolean(String value) {
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        throw BotException.invalid(key + " must be true or false");
    }

    private String requireEnum(String value, String... allowed) {
        String input = value.trim();
        for (String option : allowed)
            if (option.equalsIgnoreCase(input)) return option;
        throw BotException.invalid(key + " must be one of " + String.join(", ", allowed));
    }

    private void requireAtLeast(int value, int minimum) {
        if (value < minimum) throw BotException.invalid(key + " must be at least " + minimum);
    }
}
