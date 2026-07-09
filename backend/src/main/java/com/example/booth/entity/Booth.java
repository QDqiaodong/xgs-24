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
}
