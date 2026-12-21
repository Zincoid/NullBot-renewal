package com.zincoid.nullbot.bot.spi.port;

/**
 * SPI 异常：适配器能力未实现、参数非法或协议调用失败。
 * <p>SPI exception: an adapter capability is unsupported, an argument is invalid, or a call fails.</p>
 */
public class SpiException extends RuntimeException {

    /**
     * 异常语义分类。
     * <p>Semantic classification of an SPI failure.</p>
     */
    public enum Kind {
        UNSUPPORTED,
        INVALID,
        FAILURE
    }

    private final Kind kind;

    /**
     * 创建默认的调用失败异常。
     * <p>Creates a call-failure exception.</p>
     *
     * @param message the error message
     */
    public SpiException(String message) {
        this(Kind.FAILURE, message, null);
    }

    /**
     * 创建带原因的调用失败异常。
     * <p>Creates a call-failure exception with a cause.</p>
     *
     * @param message the error message
     * @param cause   the cause
     */
    public SpiException(String message, Throwable cause) {
        this(Kind.FAILURE, message, cause);
    }

    /**
     * 按语义分类创建异常，供静态工厂与适配器子类使用。
     * <p>Creates an exception with a semantic kind, for static factories and adapter subclasses.</p>
     *
     * @param kind    the error kind
     * @param message the error message
     * @param cause   the cause, nullable
     */
    protected SpiException(Kind kind, String message, Throwable cause) {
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

    /**
     * 构造「能力未实现」异常。
     * <p>Builds an unsupported-capability exception.</p>
     *
     * @param operation the unsupported operation name
     * @return the exception
     */
    public static SpiException unsupported(String operation) {
        return new SpiException(Kind.UNSUPPORTED, "Operation not supported: " + operation, null);
    }

    /**
     * 构造「入参非法」异常。
     * <p>Builds an invalid-argument exception.</p>
     *
     * @param message the error message
     * @return the exception
     */
    public static SpiException invalid(String message) {
        return new SpiException(Kind.INVALID, message, null);
    }

    /**
     * 构造带原因的「入参非法」异常。
     * <p>Builds an invalid-argument exception with a cause.</p>
     *
     * @param message the error message
     * @param cause   the cause
     * @return the exception
     */
    public static SpiException invalid(String message, Throwable cause) {
        return new SpiException(Kind.INVALID, message, cause);
    }

    /**
     * 构造「协议调用失败」异常。
     * <p>Builds a protocol call-failure exception.</p>
     *
     * @param message the error message
     * @return the exception
     */
    public static SpiException failure(String message) {
        return new SpiException(Kind.FAILURE, message, null);
    }

    /**
     * 构造带原因的「协议调用失败」异常。
     * <p>Builds a protocol call-failure exception with a cause.</p>
     *
     * @param message the error message
     * @param cause   the cause
     * @return the exception
     */
    public static SpiException failure(String message, Throwable cause) {
        return new SpiException(Kind.FAILURE, message, cause);
    }
}
