package com.example.booth.dto;

import lombok.Data;

/** 单件核验请求（接收/拒收） */
@Data
public class ItemVerifyRequest {

    /** 批次单件ID */
    private Long itemId;

    /** 批次ID（二次校验，防止拿他批单件提交） */
    private Long batchId;

    /** 核验结果：ACCEPTED / REJECTED */
    private String result;

    /** 接收时必选：目标区域（须属于目标门店） */
    private Long toAreaId;

    /** 拒收时必填：拒收原因 */
    private String rejectReason;

    /** 核验操作人 */
    private String operator;
}
