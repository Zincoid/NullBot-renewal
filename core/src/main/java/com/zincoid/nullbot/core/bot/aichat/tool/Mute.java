package com.zincoid.nullbot.core.bot.aichat.tool;

import com.zincoid.nullbot.core.module.ai.tool.Tool;
import com.zincoid.nullbot.core.module.ai.tool.ToolHost;
import com.zincoid.nullbot.core.module.ai.tool.ToolDefinition;
import com.zincoid.nullbot.core.module.ai.tool.ToolRes;
import com.zincoid.nullbot.core.platform.util.JsonUtils;
import org.springframework.stereotype.Component;

/**
 * 禁言工具：对当前群成员执行禁言或解除禁言。
 * <p>Mute tool: mutes or unmutes a member of the current group.</p>
 */
@Component
public class Mute implements Tool {

    @Override
    public ToolDefinition definition() {
        return ToolDefinition.builder("mute", """
                        Mutes a member of the current group chat.
                        Use 0 minutes to unmute.""")
                .addString("user", "target user id", true)
                .addInteger("minutes", "duration in minutes, 0 to unmute", true)
                .build();
    }

    @Override
    public ToolRes run(ToolHost host, String args) {
        Args _args = JsonUtils.parse(args, Args.class);
        if (_args.user == null || _args.user.isBlank())
            return ToolRes.error("Missing user");
        if (_args.minutes == null)
            return ToolRes.error("Missing minutes");
        return host.mute(_args.user, _args.minutes);
    }

    private record Args(String user, Integer minutes) {
    }
}
