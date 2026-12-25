package com.zincoid.nullbot.core.console.controller;

import com.zincoid.nullbot.core.console.dto.FileUpdate;
import com.zincoid.nullbot.core.console.dto.FileView;
import com.zincoid.nullbot.core.console.dto.PageView;
import com.zincoid.nullbot.core.console.util.ConsoleDownloads;
import com.zincoid.nullbot.core.console.util.ConsoleValidation;
import com.zincoid.nullbot.core.module.file.FileService;
import com.zincoid.nullbot.core.platform.exception.BotException;
import com.zincoid.nullbot.core.platform.persistence.enums.BizType;
import com.zincoid.nullbot.core.platform.persistence.po.File;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 控制台文件接口：分页、上传、修改、删除与内容读取。
 * <p>Console file API: paging, upload, update, delete, and content reads.</p>
 */
@RestController
@RequestMapping("/console/files")
@SecurityRequirement(name = "console-token")
@RequiredArgsConstructor
public class FileController {

    private static final String UPLOADER = "console";

    private final FileService fileService;

    // ════ Query ═══════════════════

    /**
     * 分页查询文件。
     * <p>Pages stored files.</p>
     *
     * @param type    business type value, nullable for all types
     * @param keyword keyword matched against the description and original filename, nullable
     * @param page    one-based page number
     * @param size    page size
     * @return the file page
     */
    @GetMapping
    public PageView<FileView> list(
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size) {
        BizType bizType = type == null ? null : bizType(type);
        return PageView.of(fileService.page(bizType, keyword, page, size), FileView::of);
    }

    // ════ Upload ══════════════════

    /**
     * 上传单个文件。
     * <p>Uploads a single file.</p>
     *
     * @param type        business type value
     * @param description optional description
     * @param file        uploaded file
     * @return the created file
     */
    @PostMapping
    public ResponseEntity<FileView> upload(
            @RequestParam Integer type,
            @RequestParam(required = false) String description,
            @RequestParam("file") MultipartFile file) {
        BizType bizType = bizType(type);
        MultipartFile upload = ConsoleValidation.requiredFile(file);
        String text = ConsoleValidation.text(description, 255, "description");
        File saved = fileService.save(UPLOADER, bizType, upload, text);
        return ResponseEntity.status(HttpStatus.CREATED).body(FileView.of(saved));
    }

    // ════ Update ══════════════════

    /**
     * 修改文件的原始文件名与描述。
     * <p>Updates the original filename and description of a file.</p>
     *
     * @param id   record id
     * @param body the new file information
     * @return the updated file
     */
    @PutMapping("/{id}")
    public FileView update(@PathVariable Long id, @Valid @RequestBody FileUpdate body) {
        File file = file(id);
        String original = body.original().trim();
        String description = ConsoleValidation.text(body.description(), 255, "description");
        fileService.update(id, original, description);
        file.setOriginal(original);
        file.setDescription(description);
        return FileView.of(file);
    }

    // ════ Content ═════════════════

    /**
     * 读取已存储文件的内容。
     * <p>Reads the stored content of a file.</p>
     *
     * @param id record id
     * @return the stored file as an attachment
     */
    @GetMapping("/{id}/content")
    public ResponseEntity<Resource> content(@PathVariable Long id) {
        File file = file(id);
        Path path = fileService.path(file);
        if (!Files.isRegularFile(path))
            throw BotException.notFound("File content not found: " + id);
        return ConsoleDownloads.attachment(path, file.getOriginal(), file.getStored());
    }

    // ════ Delete ══════════════════

    /**
     * 删除文件记录与磁盘文件。
     * <p>Deletes a file record and its stored file.</p>
     *
     * @param id record id
     * @return an empty response
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        File file = file(id);
        fileService.delete(file.getId());
        return ResponseEntity.noContent().build();
    }

    // ════ Helpers ═════════════════

    private File file(Long id) {
        File file = fileService.getById(id);
        if (file == null) throw BotException.notFound("File not found: " + id);
        return file;
    }

    private static BizType bizType(Integer value) {
        BizType type = BizType.fromValue(value);
        if (type == null)
            throw BotException.invalid("Unknown biz type: " + value);
        return type;
    }
}
