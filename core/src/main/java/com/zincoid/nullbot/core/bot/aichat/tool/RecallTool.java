package com.zincoid.nullbot.core.bot.aichat.tool;

import com.zincoid.nullbot.core.module.ai.tool.Tool;
import com.zincoid.nullbot.core.module.ai.tool.ToolHost;
import com.zincoid.nullbot.core.module.ai.tool.ToolDefinition;
import com.zincoid.nullbot.core.module.ai.tool.ToolRes;
import com.zincoid.nullbot.core.platform.util.JsonUtils;
import org.springframework.stereotype.Component;

/**
 * 消息撤回工具：按消息 ID 撤回当前会话中的消息。
 * <p>Message recall tool: recalls a message in the current chat by message id.</p>
 */
@Component
public class RecallTool implements Tool {

    @Override
    public ToolDefinition definition() {
        return ToolDefinition.builder("recall", """
                        Recalls a message in the current chat by message id.
                        Use the id from the [id=...] prefix in the message history.""")
                .addString("id", "message id", true)
                .build();
    }

    @Override
    public ToolRes run(ToolHost host, String json) {
        Args args = JsonUtils.parse(json, Args.class);
        if (args.id == null || args.id.isBlank())
            return ToolRes.error("Missing message id");
        return host.recall(args.id);
    }

    private record Args(String id) {
    }
}
