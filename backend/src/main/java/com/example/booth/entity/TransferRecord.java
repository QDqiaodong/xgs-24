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

    /** 关联交接批次ID，历史单件调配为 null */
    private Long handoverBatchId;

    /** 关联批次单件ID，历史单件调配为 null */
    private Long handoverItemId;

    private LocalDateTime createdAt;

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

    /** 关联批次编号，历史单件调配为 null（旧数据按原样读取） */
    @TableField(exist = false)
    private String handoverBatchNo;

    /** 批次单件核验结果：ACCEPTED/REJECTED，历史单件调配为 null */
    @TableField(exist = false)
    private String handoverResult;
}
