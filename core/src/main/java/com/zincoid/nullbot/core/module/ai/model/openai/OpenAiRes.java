package com.zincoid.nullbot.core.module.ai.model.openai;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.zincoid.nullbot.core.module.ai.model.ModelRes;
import com.zincoid.nullbot.core.module.ai.model.ModelUsage;
import com.zincoid.nullbot.core.module.ai.tool.ToolCall;
import com.zincoid.nullbot.core.platform.exception.BotException;

import java.util.List;

/**
 * OpenAI 兼容的 Chat Completions 响应体。
 * <p>OpenAI-compatible Chat Completions response body.</p>
 *
 * @param choices the response choices
 * @param usage   the token usage, nullable when omitted by the provider
 */
public record OpenAiRes(List<Choice> choices, Usage usage) {

    public record Choice(Message message) {}

    public record Message(String content,
                          @JsonProperty("reasoning_content") String reasoning,
                          @JsonProperty("tool_calls") List<ToolCallNode> tcns) {}

    public record ToolCallNode(String id, Function function) {}

    public record Function(String name, String arguments) {}

    public record Usage(@JsonProperty("prompt_tokens") Integer promptTokens,
                        @JsonProperty("completion_tokens") Integer completionTokens) {}

    /**
     * 转换为模型响应。
     * <p>Converts to the model response.</p>
     *
     * @return the model response
     */
    public ModelRes toModelRes() {
        Message msg = choices == null || choices.isEmpty()
                ? null
                : choices.getFirst().message();
        if (msg == null)
            throw BotException.external("AI no message");
        ModelUsage tokens = usage == null
                ? null
                : new ModelUsage(usage.promptTokens(), usage.completionTokens());
        String content = msg.content() == null
                ? "" : msg.content();
        String reasoning = msg.reasoning() == null
                ? "" : msg.reasoning();
        List<ToolCallNode> tcns = msg.tcns();
        if (tcns == null || tcns.isEmpty()) {
            if (content.isBlank() && !reasoning.isBlank())
                throw BotException.external("AI reasoning truncated");
            return ModelRes.text(content, reasoning, tokens);
        }
        List<ToolCall> tcs = tcns.stream()
                .map(node -> new ToolCall(
                        node.id(),
                        node.function().name(),
                        node.function().arguments()
                ))
                .toList();
        return ModelRes.tool(tcs, reasoning, tokens);
    }
}
