package com.zincoid.nullbot.core.platform.exception;

/**
 * 核心运行异常：通过语义分类 {@link Kind} 表达业务、依赖与内部故障。
 * <p>Core runtime exception carrying a semantic {@link Kind} for domain, dependency, and internal failures.</p>
 */
public final class BotException extends RuntimeException {

    /**
     * 异常语义分类。
     * <p>Semantic classification of a core failure.</p>
     */
    public enum Kind {
        INVALID,
        NOT_FOUND,
        CONFLICT,
        UNAVAILABLE,
        EXTERNAL,
        INTERNAL
    }

    private final Kind kind;

    private BotException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    /**
     * 返回异常语义分类。
     * <p>Returns the semantic kind of this exception.</p>
     *
     * @return the error kind
     */
    public Kind kind() {
        return kind;
    }

    // ════ Factories ═══════════════

    /**
     * 构造「参数或输入非法」异常。
     * <p>Builds an invalid-input exception.</p>
     *
     * @param message the error message
     * @return the exception
     */
    public static BotException invalid(String message) {
        return new BotException(Kind.INVALID, message, null);
    }

    /**
     * 构造带原因的「参数或输入非法」异常。
     * <p>Builds an invalid-input exception with a cause.</p>
     *
     * @param message the error message
     * @param cause   the cause
     * @return the exception
     */
    public static BotException invalid(String message, Throwable cause) {
        return new BotException(Kind.INVALID, message, cause);
    }

    /**
     * 构造「资源不存在」异常。
     * <p>Builds a not-found exception.</p>
     *
     * @param message the error message
     * @return the exception
     */
    public static BotException notFound(String message) {
        return new BotException(Kind.NOT_FOUND, message, null);
    }

    /**
     * 构造带原因的「资源不存在」异常。
     * <p>Builds a not-found exception with a cause.</p>
     *
     * @param message the error message
     * @param cause   the cause
     * @return the exception
     */
    public static BotException notFound(String message, Throwable cause) {
        return new BotException(Kind.NOT_FOUND, message, cause);
    }

    /**
     * 构造「状态或唯一性冲突」异常。
     * <p>Builds a state or uniqueness conflict exception.</p>
     *
     * @param message the error message
     * @return the exception
     */
    public static BotException conflict(String message) {
        return new BotException(Kind.CONFLICT, message, null);
    }

    /**
     * 构造带原因的「状态或唯一性冲突」异常。
     * <p>Builds a state or uniqueness conflict exception with a cause.</p>
     *
     * @param message the error message
     * @param cause   the cause
     * @return the exception
     */
    public static BotException conflict(String message, Throwable cause) {
        return new BotException(Kind.CONFLICT, message, cause);
    }

    /**
     * 构造「依赖或服务不可用」异常。
     * <p>Builds a service-unavailable exception.</p>
     *
     * @param message the error message
     * @return the exception
     */
    public static BotException unavailable(String message) {
        return new BotException(Kind.UNAVAILABLE, message, null);
    }

    /**
     * 构造带原因的「依赖或服务不可用」异常。
     * <p>Builds a service-unavailable exception with a cause.</p>
     *
     * @param message the error message
     * @param cause   the cause
     * @return the exception
     */
    public static BotException unavailable(String message, Throwable cause) {
        return new BotException(Kind.UNAVAILABLE, message, cause);
    }

    /**
     * 构造「外部依赖调用失败」异常。
     * <p>Builds an external-dependency failure exception.</p>
     *
     * @param message the error message
     * @return the exception
     */
    public static BotException external(String message) {
        return new BotException(Kind.EXTERNAL, message, null);
    }

    /**
     * 构造带原因的「外部依赖调用失败」异常。
     * <p>Builds an external-dependency failure exception with a cause.</p>
     *
     * @param message the error message
     * @param cause   the cause
     * @return the exception
     */
    public static BotException external(String message, Throwable cause) {
        return new BotException(Kind.EXTERNAL, message, cause);
    }

    /**
     * 构造「内部故障」异常。
     * <p>Builds an internal-failure exception.</p>
     *
     * @param message the error message
     * @return the exception
     */
    public static BotException internal(String message) {
        return new BotException(Kind.INTERNAL, message, null);
    }

    /**
     * 构造带原因的「内部故障」异常。
     * <p>Builds an internal-failure exception with a cause.</p>
     *
     * @param message the error message
     * @param cause   the cause
     * @return the exception
     */
    public static BotException internal(String message, Throwable cause) {
        return new BotException(Kind.INTERNAL, message, cause);
    }
}
