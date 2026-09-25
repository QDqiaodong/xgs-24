package com.example.booth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("handover_batch")
public class HandoverBatch {

    /** 待发出（草稿） */
    public static final String STATUS_PENDING = "PENDING";
    /** 待接收（已发出） */
    public static final String STATUS_IN_TRANSIT = "IN_TRANSIT";
    /** 已收口 */
    public static final String STATUS_CLOSED = "CLOSED";
    /** 已撤回 */
    public static final String STATUS_WITHDRAWN = "WITHDRAWN";

    /** 全部接收 */
    public static final String RESULT_ALL_ACCEPTED = "ALL_ACCEPTED";
    /** 全部拒收 */
    public static final String RESULT_ALL_REJECTED = "ALL_REJECTED";
    /** 部分完成 */
    public static final String RESULT_PARTIAL = "PARTIAL";

    @TableId(type = IdType.AUTO)
    private Long id;

    private String batchNo;

    private Long fromStoreId;

    private Long toStoreId;

    /** PENDING / IN_TRANSIT / CLOSED / WITHDRAWN */
    private String status;

    /** ALL_ACCEPTED / ALL_REJECTED / PARTIAL，仅 CLOSED 有值 */
    private String closeResult;

    private Integer totalCount;

    private Integer processedCount;

    private Integer acceptedCount;

    private Integer rejectedCount;

    private String remark;

    private String initiatedBy;

    private String issuedBy;

    private String closedBy;

    private String withdrawnBy;

    @Version
    private Integer version;

    private LocalDateTime initiatedAt;

    private LocalDateTime issuedAt;

    private LocalDateTime closedAt;

    private LocalDateTime withdrawnAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String fromStoreName;

    @TableField(exist = false)
    private String toStoreName;

    @TableField(exist = false)
    private List<HandoverItem> items;
}
