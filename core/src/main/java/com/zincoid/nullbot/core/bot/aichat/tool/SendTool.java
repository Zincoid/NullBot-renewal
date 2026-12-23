package com.zincoid.nullbot.core.bot.aichat.tool;

import com.zincoid.nullbot.core.bot.aichat.ChatText;
import com.zincoid.nullbot.core.module.ai.tool.Tool;
import com.zincoid.nullbot.core.module.ai.tool.ToolDefinition;
import com.zincoid.nullbot.core.module.ai.tool.ToolHost;
import com.zincoid.nullbot.core.module.ai.tool.ToolRes;
import com.zincoid.nullbot.core.module.file.FileService;
import com.zincoid.nullbot.core.platform.persistence.po.File;
import com.zincoid.nullbot.core.platform.util.JsonUtils;
import com.zincoid.nullbot.core.platform.util.MimeUtils;
import com.zincoid.nullbot.spi.model.MsgContent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 消息发送工具：在最终回复前向当前会话发送文本或媒体（图片、视频、音频），也可标记为本轮最终消息。
 * <p>Message tool: sends text or media (image, video, audio) to the current chat before the final reply, or marks the message as the final one.</p>
 */
@Component
@RequiredArgsConstructor
public class SendTool implements Tool {

    private final FileService fileService;

    @Override
    public ToolDefinition definition() {
        return ToolDefinition.builder("send", """
                        Sends exactly one chat bubble to the current chat; call it multiple times for multiple messages.
                        Never put line breaks between separate chat messages in one call.
                        Set last=true when this message completes your answer; no separate final reply will be sent.
                        Set file to attach a collection image, video, or audio by file id from the search tool.""")
                .addString("content", "message text, optional when file is set")
                .addInteger("file", "collection file id from the search tool, optional")
                .addString("reply", "message id to quote, optional")
                .addBoolean("last", "set true when this message completes your answer", false)
                .build();
    }

    @Override
    public ToolRes run(ToolHost host, String json) {
        Args args = JsonUtils.parse(json, Args.class);
        String content = ChatText.clean(args.content);
        MsgContent.Builder builder = MsgContent.builder();
        if (!content.isBlank()) builder.text(content);
        boolean attached = args.file != null && attach(builder, args.file);
        if (content.isBlank() && !attached)
            return ToolRes.error(args.file == null ? "Missing content or file" : "No valid media: " + args.file);
        if (args.reply != null && !args.reply.isBlank()) builder.reply(args.reply);
        return host.send(builder.build(), Boolean.TRUE.equals(args.last));
    }

    private boolean attach(MsgContent.Builder builder, long id) {
        File file = fileService.getById(id);
        if (file == null) return false;
        String mime = MimeUtils.mime(file.getStored());
        if (mime == null) mime = MimeUtils.mime(file.getOriginal());
        if (mime == null) return false;
        if (mime.startsWith("image/")) builder.image(fileService.uri(file));
        else if (mime.startsWith("video/")) builder.video(fileService.uri(file));
        else if (mime.startsWith("audio/")) builder.voice(fileService.uri(file));
        else return false;
        return true;
    }

    private record Args(String content, Long file, String reply, Boolean last) {
    }
}
