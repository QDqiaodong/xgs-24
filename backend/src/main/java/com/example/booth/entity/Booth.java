package com.example.booth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("booth")
public class Booth {

    /** 在用 */
    public static final String STATUS_IN_USE = "IN_USE";
    /** 维修中 */
    public static final String STATUS_UNDER_REPAIR = "UNDER_REPAIR";
    /** 已停用 */
    public static final String STATUS_DEACTIVATED = "DEACTIVATED";

    @TableId(type = IdType.AUTO)
    private Long id;

    private String boothNo;

    private String material;

    private String dimensions;

    private String imageUrl;

    /** 卡座状态：IN_USE / UNDER_REPAIR / DEACTIVATED */
    private String status;

    private Long currentStoreId;

    private Long currentAreaId;

    private Long initialStoreId;

    private Long initialAreaId;

    /** 当前占用该卡座的未结束交接批次ID；未被批次占用时为 null */
    private Long activeBatchId;

    private Integer isDeleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String currentStoreName;

    @TableField(exist = false)
    private String currentAreaName;

    @TableField(exist = false)
    private String initialStoreName;

    @TableField(exist = false)
    private String initialAreaName;

    /** 列表展示用：所属未结束批次编号 */
    @TableField(exist = false)
    private String activeBatchNo;
}
