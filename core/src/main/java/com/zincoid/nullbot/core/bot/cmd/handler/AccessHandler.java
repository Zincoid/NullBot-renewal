package com.zincoid.nullbot.core.bot.cmd.handler;

import com.zincoid.nullbot.core.bot.cmd.CmdContext;
import com.zincoid.nullbot.spi.event.GroupEvent;
import com.zincoid.nullbot.spi.event.MsgEvent;
import com.zincoid.nullbot.core.module.common.GroupService;
import com.zincoid.nullbot.core.module.common.UserService;
import com.zincoid.nullbot.core.module.i18n.Text;
import com.zincoid.nullbot.core.platform.persistence.enums.Access;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 权限处理器：在指令执行前校验群与用户的限权等级。
 * <p>Access handler: checks group and user access levels before command execution.</p>
 */
@Slf4j
@Order(1)
@Component
@RequiredArgsConstructor
public class AccessHandler implements CmdHandler {

    private final GroupService groupService;
    private final UserService userService;

    // ════ Handle ══════════════════

    @Override
    public void handle(CmdContext ctx, CmdChain chain) {
        if (!ctx.checkAccess()) {
            chain.doHandle(ctx);
            return;
        }
        Access required = ctx.cmd().getAccess();
        MsgEvent event = ctx.event();
        boolean allowed = event instanceof GroupEvent e
                ? checkGroup(ctx, required, e.groupId(), event.userId())
                : checkUser(ctx, required, event.userId());
        if (allowed) chain.doHandle(ctx);
    }

    // ════ Helpers ═════════════════

    private boolean checkGroup(CmdContext ctx, Access required, String groupId, String userId) {
        Access groupAccess = groupService.getAccess(groupId);
        if (groupAccess.getValue() < required.getValue()) {
            log.info("Group access denied: group={}, required={}, actual={}",
                    groupId, required.getLabel(), groupAccess.getLabel());
            ctx.send(Text.GROUP_ACCESS_DENIED, required.getValue(), groupAccess.getValue());
            return false;
        }
        return checkUser(ctx, required, userId);
    }

    private boolean checkUser(CmdContext ctx, Access required, String userId) {
        Access userAccess = userService.getAccess(userId);
        if (userAccess.getValue() < required.getValue()) {
            log.info("User access denied: required={}, actual={}",
                    required.getLabel(), userAccess.getLabel());
            ctx.send(Text.ACCESS_DENIED, required.getValue(), userAccess.getValue());
            return false;
        }
        return true;
    }
}
