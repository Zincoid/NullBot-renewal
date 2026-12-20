package com.zincoid.nullbot.console.controller;

import com.zincoid.nullbot.console.dto.MemoryChatView;
import com.zincoid.nullbot.console.dto.MemoryDetailView;
import com.zincoid.nullbot.console.dto.MemoryView;
import com.zincoid.nullbot.console.exception.ConsoleException;
import com.zincoid.nullbot.console.service.ChatNameService;
import com.zincoid.nullbot.console.util.ConsoleValidation;
import com.zincoid.nullbot.module.memory.MemoryService;
import com.zincoid.nullbot.platform.persistence.enums.ChatType;
import com.zincoid.nullbot.platform.persistence.po.Memory;
import com.zincoid.nullbot.platform.util.ChatIds;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 控制台记忆接口：按会话浏览 AI 情景摘要与长期事实，并支持删除。
 * <p>Console memory API: browses AI episodic summaries and long-term facts by chat, and supports deletion.</p>
 */
@RestController
@RequestMapping("/console/memories")
@SecurityRequirement(name = "console-token")
@RequiredArgsConstructor
public class MemoryController {

    private final MemoryService memoryService;
    private final ChatNameService chatNameService;

    // ════ Chats ═══════════════════

    /**
     * 列出有记忆的会话，按最近记忆更新时间倒序。
     * <p>Lists chats that have memories, newest memory update first.</p>
     *
     * @return the memory chat views
     */
    @GetMapping("/chats")
    public List<MemoryChatView> chats() {
        List<MemoryService.ChatSummary> summaries = memoryService.chats();
        Map<String, String> names = chatNameService.resolve(
                summaries.stream().map(MemoryService.ChatSummary::chatId).toList());
        return summaries.stream()
                .map(summary -> {
                    String chatId = summary.chatId();
                    ChatType type = ChatIds.type(chatId);
                    return new MemoryChatView(
                            chatId,
                            names.get(chatId),
                            type == null ? "unknown" : type.getLabel(),
                            summary.episodic(),
                            summary.semantic(),
                            summary.lastAt());
                })
                .toList();
    }

    // ════ Memories ════════════════

    /**
     * 返回指定会话的情景摘要与长期事实。
     * <p>Returns the episodic summary and long-term facts of the given chat.</p>
     *
     * @param chatId composite chat id
     * @return the memory detail
     */
    @GetMapping
    public MemoryDetailView detail(@RequestParam(required = false) String chatId) {
        String id = ConsoleValidation.required(chatId, 64, "chatId");
        Memory episodic = memoryService.getEpisodic(id);
        List<Memory> semantic = memoryService.listSemantic(id);
        return new MemoryDetailView(
                id,
                episodic == null ? null : MemoryView.of(episodic),
                semantic.stream().map(MemoryView::of).toList());
    }

    /**
     * 清空指定会话的情景摘要。
     * <p>Clears the episodic summary of the given chat.</p>
     *
     * @param chatId composite chat id
     * @return an empty response
     */
    @DeleteMapping("/episodic")
    public ResponseEntity<Void> clearEpisodic(@RequestParam(required = false) String chatId) {
        memoryService.clearEpisodic(ConsoleValidation.required(chatId, 64, "chatId"));
        return ResponseEntity.noContent().build();
    }

    /**
     * 清空指定会话的全部长期事实。
     * <p>Clears every long-term fact of the given chat.</p>
     *
     * @param chatId composite chat id
     * @return an empty response
     */
    @DeleteMapping("/semantic")
    public ResponseEntity<Void> clearSemantic(@RequestParam(required = false) String chatId) {
        memoryService.clearSemantic(ConsoleValidation.required(chatId, 64, "chatId"));
        return ResponseEntity.noContent().build();
    }

    /**
     * 删除指定会话的一条长期事实。
     * <p>Deletes one long-term fact of the given chat.</p>
     *
     * @param id     the memory id
     * @param chatId composite chat id
     * @return an empty response
     */
    @DeleteMapping("/semantic/{id}")
    public ResponseEntity<Void> deleteSemantic(@PathVariable long id,
                                               @RequestParam(required = false) String chatId) {
        String chat = ConsoleValidation.required(chatId, 64, "chatId");
        if (!memoryService.deleteSemantic(chat, id))
            throw new ConsoleException(HttpStatus.NOT_FOUND, "Memory not found: " + id);
        return ResponseEntity.noContent().build();
    }
}
