package com.example.booth.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 卡座交接占用：以 booth_id 为主键，保证同一卡座同一时刻只能属于一个未结束批次。
 */
@Data
@TableName("booth_handover_lock")
public class BoothHandoverLock {
    @TableId
    private Long boothId;

    private Long batchId;

    private LocalDateTime lockedAt;
}
