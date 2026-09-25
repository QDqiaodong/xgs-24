package com.example.booth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("handover_item")
public class HandoverItem {

    /** 接收 */
    public static final String RESULT_ACCEPTED = "ACCEPTED";
    /** 拒收 */
    public static final String RESULT_REJECTED = "REJECTED";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long batchId;

    private Long boothId;

    private String boothNo;

    /** 来源门店ID（发起时快照） */
    private Long fromStoreId;

    /** 来源区域ID（发起时快照） */
    private Long fromAreaId;

    /** 发起时卡座状态快照 */
    private String boothStatusSnapshot;

    /** 核验结果：ACCEPTED / REJECTED，null 表示待处理 */
    private String result;

    private Long toAreaId;

    private String rejectReason;

    private String verifiedBy;

    private LocalDateTime verifiedAt;

    /** 最终去向门店 */
    private Long finalStoreId;

    /** 最终去向区域 */
    private Long finalAreaId;

    @Version
    private Integer itemVersion;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ===== 查询联表填充字段 =====

    @TableField(exist = false)
    private String material;

    @TableField(exist = false)
    private String dimensions;

    @TableField(exist = false)
    private String fromStoreName;

    @TableField(exist = false)
    private String fromAreaName;

    @TableField(exist = false)
    private String toStoreName;

    @TableField(exist = false)
    private String toAreaName;

    @TableField(exist = false)
    private String finalStoreName;

    @TableField(exist = false)
    private String finalAreaName;

    /** 发起时间（取批次的 initiated_at） */
    @TableField(exist = false)
    private LocalDateTime batchInitiatedAt;

    /** 批次状态，单件追溯页使用 */
    @TableField(exist = false)
    private String batchStatus;

    /** 批次编号，单件追溯页使用 */
    @TableField(exist = false)
    private String batchNo;
}
