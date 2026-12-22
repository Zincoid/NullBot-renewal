package com.zincoid.nullbot.plugin.game;

import com.zincoid.nullbot.plugin.game.cmd.GuessCmd;
import com.zincoid.nullbot.plugin.game.cmd.QuizCmd;
import com.zincoid.nullbot.plugin.game.cmd.WifeCmd;
import com.zincoid.nullbot.plugin.game.service.GameResources;
import com.zincoid.nullbot.core.bot.cmd.Cmd;
import com.zincoid.nullbot.core.bot.plugin.Plugin;
import com.zincoid.nullbot.core.bot.plugin.PluginContext;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 游戏插件：Wife、Guess 与 Quiz 共用一个插件数据目录。
 * <p>Game plugin: Wife, Guess, and Quiz share one plugin data directory.</p>
 */
@Slf4j
public class GamePlugin implements Plugin {

    private volatile PluginContext context;
    private volatile GameResources resources;

    @Override
    public String id() {
        return "game";
    }

    @Override
    public List<Cmd> cmds() {
        return List.of(
                new WifeCmd(context, resources),
                new GuessCmd(context, resources),
                new QuizCmd(context));
    }

    @Override
    public void start(PluginContext context) {
        Path dataDir = context.dataDir();
        try {
            Files.createDirectories(dataDir);
        } catch (IOException e) {
            log.warn("Cannot create game resource directory: {}", dataDir, e);
        }
        this.resources = new GameResources(dataDir);
        this.context = context;
        log.info("Game resources: {}", dataDir);
    }

    @Override
    public void stop() {
        this.resources = null;
        this.context = null;
    }
}
