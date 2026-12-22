package com.zincoid.nullbot.core.module.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.zincoid.nullbot.core.platform.exception.BotException;
import com.zincoid.nullbot.core.platform.persistence.enums.Access;
import com.zincoid.nullbot.core.platform.persistence.mapper.GroupMapper;
import com.zincoid.nullbot.core.platform.persistence.po.Group;
import com.zincoid.nullbot.core.platform.util.PageUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * {@link GroupService} 的默认实现。
 * <p>Default implementation of {@link GroupService}.</p>
 */
@Slf4j
@Service
public class GroupServiceImpl extends ServiceImpl<GroupMapper, Group> implements GroupService {

    // ════ Register ════════════════

    @Override
    public void register(String id, String name) {
        if (id == null || id.isBlank()) throw BotException.invalid("Missing key: id");
        if (name == null || name.isBlank()) throw BotException.invalid("Missing key: name");
        Group group = getById(id);
        if (group == null) {
            group = new Group(id, name);
            save(group);
            log.info("Group registered: {}", id);
        } else if (!name.equals(group.getName())) {
            lambdaUpdate()
                    .eq(Group::getId, id)
                    .set(Group::getName, name)
                    .update();
        }
    }

    // ════ Update ══════════════════

    @Override
    public void update(String id, String name) {
        if (name == null || name.isBlank())
            throw BotException.invalid("Missing name: " + id);
        boolean updated = lambdaUpdate()
                .eq(Group::getId, id)
                .set(Group::getName, name)
                .update();
        if (!updated) throw BotException.notFound("Group not found: " + id);
    }

    // ════ Access ══════════════════

    @Override
    public Access getAccess(String id) {
        Group group = getById(id);
        if (group == null) throw BotException.notFound("Group not found: " + id);
        return group.getAccess();
    }

    @Override
    public void setAccess(String id, Access access) {
        if (access == null) throw BotException.invalid("Missing key: access");
        boolean updated = lambdaUpdate()
                .eq(Group::getId, id)
                .set(Group::getAccess, access)
                .update();
        if (!updated) throw BotException.notFound("Group not found: " + id);
    }

    @Override
    public boolean isBanned(String id) {
        if (id == null || id.isBlank()) return false;
        Group group = getById(id);
        return group != null && group.getAccess() == Access.BANNED;
    }

    // ════ Permissions ═════════════

    @Override
    public boolean isCmdEnabled(String id) {
        if (id == null || id.isBlank()) return true;
        Group group = getById(id);
        return group == null || !Boolean.FALSE.equals(group.getCmdEnabled());
    }

    @Override
    public boolean isAiChatEnabled(String id) {
        if (id == null || id.isBlank()) return true;
        Group group = getById(id);
        return group == null || !Boolean.FALSE.equals(group.getAiChatEnabled());
    }

    @Override
    public void setCmdEnabled(String id, boolean enabled) {
        boolean updated = lambdaUpdate()
                .eq(Group::getId, id)
                .set(Group::getCmdEnabled, enabled)
                .update();
        if (!updated) throw BotException.notFound("Group not found: " + id);
    }

    @Override
    public void setAiChatEnabled(String id, boolean enabled) {
        boolean updated = lambdaUpdate()
                .eq(Group::getId, id)
                .set(Group::getAiChatEnabled, enabled)
                .update();
        if (!updated) throw BotException.notFound("Group not found: " + id);
    }

    // ════ Delete ══════════════════

    @Override
    public void delete(String id) {
        if (!removeById(id)) throw BotException.notFound("Group not found: " + id);
        log.info("Group deleted: {}", id);
    }

    // ════ Page ════════════════════

    @Override
    public Page<Group> page(String keyword, long page, long size) {
        String key = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return lambdaQuery()
                .and(key != null, q -> q.like(Group::getId, key).or().like(Group::getName, key))
                .orderByAsc(Group::getId)
                .page(PageUtils.of(page, size));
    }

}
