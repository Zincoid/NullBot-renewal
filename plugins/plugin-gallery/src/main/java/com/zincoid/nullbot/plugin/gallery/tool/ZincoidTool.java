package com.zincoid.nullbot.plugin.gallery.tool;

import com.zincoid.nullbot.core.module.ai.tool.Tool;
import com.zincoid.nullbot.core.module.ai.tool.ToolDefinition;
import com.zincoid.nullbot.core.module.ai.tool.ToolHost;
import com.zincoid.nullbot.core.module.ai.tool.ToolRes;
import com.zincoid.nullbot.plugin.gallery.service.GalleryResources;
import com.zincoid.nullbot.spi.model.MsgContent;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 随机发送一张 Zincoid 图片到当前会话。
 * <p>Sends a random Zincoid photo to the current chat.</p>
 */
@RequiredArgsConstructor
public class ZincoidTool implements Tool {

    private final GalleryResources resources;

    @Override
    public ToolDefinition definition() {
        return ToolDefinition.builder("zincoid",
                        "Sends one random photo of Zincoid in women's clothing to the current chat as the final reply.")
                .build();
    }

    @Override
    public ToolRes run(ToolHost host, String json) {
        Path path;
        try {
            path = resources.random("zincoid");
            if (path == null) return ToolRes.error("No Zincoid photos available");
            if (!Files.isReadable(path) || Files.size(path) == 0)
                return ToolRes.error("Failed to read Zincoid photo");
        } catch (IOException | UncheckedIOException | SecurityException e) {
            return ToolRes.error("Failed to read Zincoid photo");
        }
        return host.send(MsgContent.builder().image(path.toUri().toString()).build(), true);
    }
}
