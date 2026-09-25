package com.example.booth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("handover_batch_item")
public class HandoverBatchItem {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long batchId;

    private Long boothId;

    private String boothNo;

    /** 发起时来源门店快照 */
    private Long snapshotStoreId;

    /** 发起时来源区域快照 */
    private Long snapshotAreaId;

    /** 发起时卡座状态快照：IN_USE / MAINTENANCE / DISABLED */
    private String snapshotStatus;

    /** PENDING / ACCEPTED / REJECTED */
    private String itemStatus;

    /** 接收核验时选择的目标区域 */
    private Long targetAreaId;

    private String rejectReason;

    private String verifyOperator;

    private LocalDateTime verifiedAt;

    private LocalDateTime createdAt;

    @TableField(exist = false)
    private String material;

    @TableField(exist = false)
    private String dimensions;

    @TableField(exist = false)
    private String snapshotStoreName;

    @TableField(exist = false)
    private String snapshotAreaName;

    @TableField(exist = false)
    private String targetAreaName;

    /** 最终去向门店名称（接收=目标门店，拒收=来源门店） */
    @TableField(exist = false)
    private String finalStoreName;

    @TableField(exist = false)
    private String finalAreaName;
}
