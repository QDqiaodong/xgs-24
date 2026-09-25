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
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String boothNo;
    
    private String material;
    
    private String dimensions;
    
    private String imageUrl;

    /** 状态：IN_USE 在用 / MAINTENANCE 维修中 / DISABLED 停用 */
    private String status;

    private Long currentStoreId;
    
    private Long currentAreaId;
    
    private Long initialStoreId;
    
    private Long initialAreaId;
    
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

    /** 当前占用该卡座的未结束批次编号（无则为空，列表辅助展示） */
    @TableField(exist = false)
    private String activeBatchNo;

    /** 是否处于未结束交接批次中 */
    @TableField(exist = false)
    private Boolean inHandover;
}
