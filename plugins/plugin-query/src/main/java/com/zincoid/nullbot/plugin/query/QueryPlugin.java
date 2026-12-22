package com.zincoid.nullbot.plugin.query;

import com.zincoid.nullbot.core.bot.cmd.Cmd;
import com.zincoid.nullbot.core.bot.plugin.Plugin;
import com.zincoid.nullbot.core.bot.plugin.PluginContext;
import com.zincoid.nullbot.plugin.query.cmd.AaCmd;
import com.zincoid.nullbot.plugin.query.cmd.PrtsCmd;
import com.zincoid.nullbot.plugin.query.cmd.TraceCmd;
import com.zincoid.nullbot.plugin.query.config.QueryConfig;
import com.zincoid.nullbot.plugin.query.service.AaService;
import com.zincoid.nullbot.plugin.query.service.PrtsService;
import com.zincoid.nullbot.plugin.query.service.QueryHttp;
import com.zincoid.nullbot.plugin.query.service.TraceService;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 查询插件：注册 AA、PRTS 与图片溯源指令。
 * <p>Query plugin registering the AA, PRTS, and image trace commands.</p>
 */
@Slf4j
public class QueryPlugin implements Plugin {

    private volatile QueryConfig config;
    private volatile AaService aa;
    private volatile PrtsService prts;
    private volatile TraceService trace;

    @Override
    public String id() {
        return "query";
    }

    @Override
    public int apiVersion() {
        return 5;
    }

    @Override
    public List<Cmd> cmds() {
        return List.of(
                new AaCmd(aa, config),
                new PrtsCmd(prts),
                new TraceCmd(trace, config));
    }

    @Override
    public void start(PluginContext context) {
        QueryConfig loaded = QueryConfig.load(context.properties());
        QueryHttp http = new QueryHttp(context.http(), loaded);
        this.config = loaded;
        this.aa = new AaService(loaded, http);
        this.prts = new PrtsService(loaded, http);
        this.trace = new TraceService(loaded, http);
        log.info("Query config: aaKey={}, sauceNaoKey={}, aaTtl={}s, prtsTtl={}s",
                !loaded.aaApiKey().isBlank(), !loaded.sauceNaoApiKey().isBlank(),
                loaded.aaCacheTtl().toSeconds(), loaded.prtsCacheTtl().toSeconds());
    }

    @Override
    public void stop() {
        this.aa = null;
        this.prts = null;
        this.trace = null;
        this.config = null;
    }
}
