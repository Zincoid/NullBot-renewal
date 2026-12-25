package com.zincoid.nullbot.core.platform.util;

import com.zincoid.nullbot.core.platform.exception.BotException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * 文件写入与移动工具，替换已有文件时优先使用原子移动。
 * <p>File writes and moves with atomic replacement where supported.</p>
 */
public final class AtomicFiles {

    private AtomicFiles() {
    }

    // ════ Write ═══════════════════

    /**
     * 先写入同目录临时文件，写入成功后替换目标文件。自动创建缺失的父目录。
     * <p>Creates missing parent directories and replaces the target only after the writer succeeds.</p>
     *
     * @param target the target file
     * @param writer the operation that writes the temporary file
     * @throws IOException when the file cannot be written or moved
     */
    public static void write(Path target, TempWriter writer) throws IOException {
        if (target == null) throw BotException.invalid("Missing target");
        if (writer == null) throw BotException.invalid("Missing writer");

        Path file = target.toAbsolutePath().normalize();
        Path dir = file.getParent();
        if (dir == null) throw new IOException("Invalid target: " + target);
        Files.createDirectories(dir);

        Path temp = Files.createTempFile(dir, ".write-", ".tmp");
        try {
            writer.write(temp);
            moveReplace(temp, file);
        } catch (IOException | RuntimeException | Error failure) {
            cleanup(temp, failure);
            throw failure;
        }
    }

    /**
     * 通过同目录临时文件写入输入流，调用方负责关闭输入流。
     * <p>Copies through a sibling temporary file. The caller closes the input stream.</p>
     *
     * @param source the input stream
     * @param target the target file
     * @throws IOException when the file cannot be written or moved
     */
    public static void copy(InputStream source, Path target) throws IOException {
        if (source == null) throw BotException.invalid("Missing source");
        write(target, temp -> Files.copy(source, temp, StandardCopyOption.REPLACE_EXISTING));
    }

    // ════ Move ════════════════════

    /**
     * 优先原子替换目标文件，文件系统不支持时回退为普通替换。
     * <p>Replaces the target atomically when supported, falling back to a regular move.</p>
     *
     * @param source the temporary file
     * @param target the target file
     * @throws IOException when the move fails
     */
    public static void moveReplace(Path source, Path target) throws IOException {
        checkPaths(source, target);
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * 移动临时文件，目标已存在时失败。存在性检查与移动不保证原子性。
     * <p>Moves to a new target. The existence check and move may be separate operations.</p>
     *
     * @param source the temporary file
     * @param target the target file
     * @throws IOException when the move fails or the target already exists
     */
    public static void moveNew(Path source, Path target) throws IOException {
        checkPaths(source, target);
        // ATOMIC_MOVE allows the file system to replace an existing target.
        Files.move(source, target);
    }

    // ════ Helpers ═════════════════

    private static void checkPaths(Path source, Path target) {
        if (source == null) throw BotException.invalid("Missing source");
        if (target == null) throw BotException.invalid("Missing target");
    }

    private static void cleanup(Path temp, Throwable failure) {
        try {
            Files.deleteIfExists(temp);
        } catch (IOException | RuntimeException e) {
            failure.addSuppressed(e);
        }
    }

    // ════ Types ═══════════════════

    @FunctionalInterface
    public interface TempWriter {

        /**
         * 写入已创建的临时文件，返回前关闭写入流。
         * <p>Writes to the supplied temporary file and closes any output streams before returning.</p>
         *
         * @param temp the temporary file in the target directory
         * @throws IOException when writing fails
         */
        void write(Path temp) throws IOException;
    }
}
