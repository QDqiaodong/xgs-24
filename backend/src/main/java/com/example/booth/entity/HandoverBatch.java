package com.example.booth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("handover_batch")
public class HandoverBatch {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String batchNo;

    private Long fromStoreId;

    private Long toStoreId;

    /** PENDING / FINISHED / REVOKED */
    private String status;

    private Integer totalCount;

    private Integer processedCount;

    private Integer acceptedCount;

    private Integer rejectedCount;

    /** ALL_ACCEPTED / ALL_REJECTED / PARTIAL */
    private String result;

    private String dispatchOperator;

    private LocalDateTime dispatchedAt;

    private LocalDateTime closedAt;

    private LocalDateTime revokedAt;

    private String revokeOperator;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String fromStoreName;

    @TableField(exist = false)
    private String toStoreName;

    @TableField(exist = false)
    private List<HandoverBatchItem> items;
}
