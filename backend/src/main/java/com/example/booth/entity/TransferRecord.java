package com.example.booth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("transfer_record")
public class TransferRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String boothNo;
    
    private Long fromStoreId;
    
    private Long fromAreaId;
    
    private Long toStoreId;
    
    private Long toAreaId;
    
    private LocalDate transferDate;
    
    private String remark;
    
    private String operator;

    /** 所属交接批次ID，历史单件调配为空 */
    private Long handoverBatchId;

    private LocalDateTime createdAt;

    @TableField(exist = false)
    private String handoverBatchNo;

    @TableField(exist = false)
    /** 该条记录在批次中的单件核验结果：ACCEPTED / REJECTED（仅批次调配有值） */
    private String handoverItemResult;
    
    @TableField(exist = false)
    private String fromStoreName;
    
    @TableField(exist = false)
    private String fromAreaName;
    
    @TableField(exist = false)
    private String toStoreName;
    
    @TableField(exist = false)
    private String toAreaName;
    
    @TableField(exist = false)
    private String boothMaterial;
    
    @TableField(exist = false)
    private String boothDimensions;
}
