package com.zincoid.nullbot.plugin.query.cmd;

import com.zincoid.nullbot.core.bot.cmd.Cmd;
import com.zincoid.nullbot.core.bot.cmd.CmdArgs;
import com.zincoid.nullbot.core.bot.cmd.CmdContext;
import com.zincoid.nullbot.core.bot.cmd.CmdMapping;
import com.zincoid.nullbot.spi.event.GroupMsgEvent;
import com.zincoid.nullbot.spi.event.PrivateMsgEvent;
import com.zincoid.nullbot.spi.model.MsgContent;
import com.zincoid.nullbot.spi.model.MsgDetail;
import com.zincoid.nullbot.spi.model.MsgSegment;
import com.zincoid.nullbot.core.platform.persistence.enums.Language;
import com.zincoid.nullbot.plugin.query.QueryException;
import com.zincoid.nullbot.plugin.query.QueryText;
import com.zincoid.nullbot.plugin.query.config.QueryConfig;
import com.zincoid.nullbot.plugin.query.service.TraceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 图片溯源指令：引用图片后调用 SauceNAO 查询出处。
 * <p>Image trace command: queries SauceNAO for the source of a replied image.</p>
 */
@Slf4j
@CmdMapping({"Trace", "图溯源", "溯源"})
@RequiredArgsConstructor
public class TraceCmd implements Cmd {

    private final TraceService service;
    private final QueryConfig config;

    // ════ Run ═════════════════════

    @Override
    public void run(CmdContext ctx, GroupMsgEvent event, CmdArgs args) {
        handle(ctx, event.content().replyId(), args);
    }

    @Override
    public void run(CmdContext ctx, PrivateMsgEvent event, CmdArgs args) {
        handle(ctx, event.content().replyId(), args);
    }

    private void handle(CmdContext ctx, String replyId, CmdArgs args) {
        if (replyId == null)
            throw ctx.warn(QueryText.TRACE_MISSING_IMAGE);
        if (config.sauceNaoApiKey().isBlank())
            throw ctx.warn(QueryText.TRACE_NO_API_KEY);
        int count = count(ctx, args);
        MsgDetail detail;
        try {
            detail = ctx.client().getMsg(replyId);
        } catch (RuntimeException e) {
            log.warn("Cannot read replied message: {}", replyId, e);
            throw ctx.warn(QueryText.TRACE_READ_FAILED);
        }
        MsgSegment.Image image = detail.content().segments().stream()
                .filter(MsgSegment.Image.class::isInstance)
                .map(MsgSegment.Image.class::cast)
                .findFirst()
                .orElse(null);
        if (image == null)
            throw ctx.warn(QueryText.TRACE_NO_IMAGE);

        List<TraceService.TraceResult> results;
        try {
            results = service.search(image.url(), count);
        } catch (QueryException e) {
            log.warn("Trace query failed", e);
            throw ctx.warn(QueryText.TRACE_FAILED);
        }
        if (results.isEmpty())
            throw ctx.info(QueryText.TRACE_NO_MATCHES);

        for (TraceService.TraceResult result : results) {
            MsgContent.Builder builder = MsgContent.builder().text(format(ctx, result));
            if (result.thumbnail() != null && !result.thumbnail().isBlank())
                builder.image(result.thumbnail());
            ctx.send(builder.build());
        }
        log.info("Trace sent: results={}", results.size());
    }

    // ════ Helpers ═════════════════

    private static int count(CmdContext ctx, CmdArgs args) {
        if (!args.hasNext()) return 1;
        String raw = args.next();
        try {
            return Math.clamp(Integer.parseInt(raw), 1, 5);
        } catch (NumberFormatException e) {
            throw ctx.warn(QueryText.TRACE_MALFORMED_COUNT, raw);
        }
    }

    private static String format(CmdContext ctx, TraceService.TraceResult result) {
        StringBuilder text = new StringBuilder()
                .append(ctx.render(QueryText.TRACE_SIMILARITY)).append(": ")
                .append(result.similarity()).append('%')
                .append('\n').append(ctx.render(QueryText.TRACE_SOURCE)).append(": ")
                .append(result.source())
                .append('\n').append(ctx.render(QueryText.TRACE_TITLE)).append(": ")
                .append(result.title())
                .append('\n').append(ctx.render(QueryText.TRACE_AUTHOR)).append(": ")
                .append(result.author());
        if (result.url() != null && !result.url().isBlank())
            text.append('\n').append(ctx.render(QueryText.TRACE_LINK)).append(": ")
                    .append(result.url());
        return text.toString();
    }

    // ════ Cmd ═════════════════════

    @Override
    public String getHelp(Language language) {
        return language == Language.EN ? """
                Trace
                Finds the source of a replied image through SauceNAO.
                Usage: [reply image] Trace [count]
                Count: 1..5, default 1
                Aliases: 图溯源/溯源
                Access: >=0(normal)
                Note: set saucenao.api-key for higher quota.""" : """
                Trace
                通过 SauceNAO 查询引用图片的出处。
                用法：[引用图片] Trace [数量]
                数量：1~5，默认 1
                别名：图溯源/溯源
                权限：>=0(normal)
                说明：配置 saucenao.api-key 可提高额度。""";
    }
}
