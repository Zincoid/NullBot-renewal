package com.zincoid.nullbot.core.bot.aichat.tool;

import com.zincoid.nullbot.core.module.ai.tool.Tool;
import com.zincoid.nullbot.core.module.ai.tool.ToolHost;
import com.zincoid.nullbot.core.module.ai.tool.ToolDefinition;
import com.zincoid.nullbot.core.module.ai.tool.ToolRes;
import com.zincoid.nullbot.core.module.file.FileService;
import com.zincoid.nullbot.core.platform.persistence.enums.BizType;
import com.zincoid.nullbot.core.platform.persistence.po.File;
import com.zincoid.nullbot.core.platform.util.JsonUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 文件搜索工具：按业务类型与关键词搜索已存储的文件并返回文件 ID。
 * <p>File search tool: searches stored files by business type and keyword, returning file ids.</p>
 */
@Component
@RequiredArgsConstructor
public class Search implements Tool {

    private static final int DEFAULT_LIMIT = 128;
    private static final int MAX_LIMIT = 256;
    private static final Set<String> TYPES = Arrays.stream(BizType.values())
            .map(BizType::getLabel)
            .collect(Collectors.toUnmodifiableSet());

    private final FileService fileService;

    @Override
    public ToolDefinition definition() {
        return ToolDefinition.builder("search", """
                        Searches stored collection files of a business type by keyword.
                        Returns file ids; use send with file=<id> to send one.""")
                .addEnum("type", "file business type", TYPES, true)
                .addString("keyword", "keyword matched against description or filename, optional")
                .addInteger("limit", "max results, default 128, max 256")
                .build();
    }

    @Override
    public ToolRes run(ToolHost host, String args) {
        Args _args = JsonUtils.parse(args, Args.class);
        BizType type = BizType.fromLabel(_args.type);
        if (type == null) return ToolRes.error("Unknown type: " + _args.type);
        int limit = _args.limit == null ? DEFAULT_LIMIT : Math.clamp(_args.limit, 1, MAX_LIMIT);
        List<File> files = fileService.search(type, _args.keyword, limit);
        if (files.isEmpty()) return ToolRes.success("No files found");
        StringBuilder text = new StringBuilder("Files: ");
        for (File file : files) {
            text.append("\n- id=").append(file.getId())
                    .append(", name=").append(file.getOriginal());
            String description = file.getDescription();
            if (description != null && !description.isBlank())
                text.append(", description=").append(description);
        }
        return ToolRes.success(text.toString());
    }

    private record Args(String type, String keyword, Integer limit) {
    }
}
