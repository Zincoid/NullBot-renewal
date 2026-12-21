package com.zincoid.nullbot.bot.spi.port;

import com.zincoid.nullbot.bot.spi.event.BotEvent;

/**
 * 入站端口：适配器把归一化事件交给业务代码。
 * <p>Inbound port: adapters deliver normalized events to business code.</p>
 */
public interface BotServer {

    /**
     * 处理来自适配器的归一化事件。
     * <p>Handles a normalized event delivered by an adapter.</p>
     *
     * @param client the outbound port for the receiving account
     * @param event  the normalized bot event
     */
    void handle(BotClient client, BotEvent event);
}
