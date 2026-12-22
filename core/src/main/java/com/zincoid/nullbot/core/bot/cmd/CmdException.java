package com.zincoid.nullbot.core.bot.cmd;

/**
 * 指令流程控制信号：向用户发送提示或告警后中止指令，不采集调用栈。
 * <p>Command flow-control signal: informs or warns the user and aborts the command without capturing a stack trace.</p>
 */
public final class CmdException extends RuntimeException {

    /**
     * 指令提示级别。
     * <p>Severity kind of a command flow-control signal.</p>
     */
    public enum Kind {
        INFO,
        WARN
    }

    private final Kind kind;

    private CmdException(Kind kind, String message) {
        super(message, null, false, false);
        this.kind = kind;
    }

    /**
     * 返回指令提示级别。
     * <p>Returns the kind of this command signal.</p>
     *
     * @return the signal kind
     */
    public Kind kind() {
        return kind;
    }

    /**
     * 构造「提示并中止」信号。
     * <p>Builds an informational abort signal.</p>
     *
     * @param message the user-visible message
     * @return the command signal
     */
    public static CmdException info(String message) {
        return new CmdException(Kind.INFO, message);
    }

    /**
     * 构造「告警并中止」信号。
     * <p>Builds a warning abort signal.</p>
     *
     * @param message the user-visible warning
     * @return the command signal
     */
    public static CmdException warn(String message) {
        return new CmdException(Kind.WARN, message);
    }
}
