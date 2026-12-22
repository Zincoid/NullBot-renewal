package com.zincoid.nullbot.plugin.gd.render;

import com.zincoid.nullbot.plugin.gd.model.GddlB20View;
import com.zincoid.nullbot.plugin.gd.model.LevelView;
import com.zincoid.nullbot.plugin.gd.model.LocalB20View;
import com.zincoid.nullbot.plugin.gd.model.SearchView;
import com.zincoid.nullbot.spi.model.MsgContent;
import com.zincoid.nullbot.core.platform.persistence.enums.Language;

/**
 * GD 输出呈现器：把视图转换为消息内容，便于之后替换为图片卡片。
 * <p>GD output presenter: turns views into message content, so it can later be replaced by image cards.</p>
 */
public interface GdPresenter {

    /**
     * 呈现搜索结果列表。
     * <p>Presents the search result list.</p>
     *
     * @param language the reply language
     * @param view     the search view
     * @return the message content
     */
    MsgContent search(Language language, SearchView view);

    /**
     * 呈现关卡详情。
     * <p>Presents the level detail.</p>
     *
     * @param language the reply language
     * @param view     the level view
     * @return the message content
     */
    MsgContent level(Language language, LevelView view);

    /**
     * 呈现 GDDL B20 排行。
     * <p>Presents the GDDL B20 rank.</p>
     *
     * @param language the reply language
     * @param view     the GDDL B20 view
     * @return the message content
     */
    MsgContent gddlB20(Language language, GddlB20View view);

    /**
     * 呈现本地 B20 排行。
     * <p>Presents the local B20 rank.</p>
     *
     * @param language the reply language
     * @param view     the local B20 view
     * @return the message content
     */
    MsgContent localB20(Language language, LocalB20View view);
}
