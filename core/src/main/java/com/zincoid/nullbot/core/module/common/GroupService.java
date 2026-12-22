package com.zincoid.nullbot.core.module.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.zincoid.nullbot.core.platform.persistence.enums.Access;
import com.zincoid.nullbot.core.platform.persistence.po.Group;

/**
 * 群记录服务：注册、改名与限权。
 * <p>Group record service: registration, rename, and access levels.</p>
 */
public interface GroupService extends IService<Group> {

    // ════ Register ════════════════

    /**
     * 注册新群，或刷新已有群的名称。
     * <p>Registers a new group or refreshes the name of an existing one.</p>
     *
     * @param id   platform group id
     * @param name current group name
     */
    void register(String id, String name);

    // ════ Update ══════════════════

    /**
     * 修改群名称。
     * <p>Renames the group.</p>
     *
     * @param id   platform group id
     * @param name new group name
     */
    void update(String id, String name);

    // ════ Access ══════════════════

    /**
     * 返回群的限权等级。
     * <p>Returns the access level of the group.</p>
     *
     * @param id platform group id
     * @return the access level
     */
    Access getAccess(String id);

    /**
     * 设置群的限权等级。
     * <p>Sets the access level of the group.</p>
     *
     * @param id     platform group id
     * @param access new access level
     */
    void setAccess(String id, Access access);

    /**
     * 判断群是否已被封禁，群记录不存在时返回 false。
     * <p>Whether the group is banned, returning false when the group record is absent.</p>
     *
     * @param id platform group id
     * @return true when the group is banned
     */
    boolean isBanned(String id);

    // ════ Permissions ═════════════

    /**
     * 返回群是否允许使用指令，记录缺失时视为允许。
     * <p>Returns whether commands are enabled for the group, treating an absent record as enabled.</p>
     *
     * @param id platform group id
     * @return true when commands are enabled
     */
    boolean isCmdEnabled(String id);

    /**
     * 返回群是否允许 AI 对话，记录缺失时视为允许。
     * <p>Returns whether AI chat is enabled for the group, treating an absent record as enabled.</p>
     *
     * @param id platform group id
     * @return true when AI chat is enabled
     */
    boolean isAiChatEnabled(String id);

    /**
     * 设置群是否允许使用指令。
     * <p>Sets whether commands are enabled for the group.</p>
     *
     * @param id      platform group id
     * @param enabled whether commands are enabled
     */
    void setCmdEnabled(String id, boolean enabled);

    /**
     * 设置群是否允许 AI 对话。
     * <p>Sets whether AI chat is enabled for the group.</p>
     *
     * @param id      platform group id
     * @param enabled whether AI chat is enabled
     */
    void setAiChatEnabled(String id, boolean enabled);

    // ════ Delete ══════════════════

    /**
     * 删除群记录。
     * <p>Deletes the group record.</p>
     *
     * @param id platform group id
     */
    void delete(String id);

    // ════ Page ════════════════════

    /**
     * 按关键词分页查询群。
     * <p>Pages groups by keyword.</p>
     *
     * @param keyword keyword matched against id or name, nullable
     * @param page    one-based page number
     * @param size    page size
     * @return the group page
     */
    Page<Group> page(String keyword, long page, long size);
}
