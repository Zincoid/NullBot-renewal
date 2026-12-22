package com.zincoid.nullbot.core.platform.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zincoid.nullbot.core.platform.persistence.enums.MemoryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@TableName("memory")
public class Memory {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String chatId;
    private MemoryType type;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
