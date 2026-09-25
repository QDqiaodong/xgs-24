package com.example.booth.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 单件核验请求。result=ACCEPTED 时 targetAreaId 必填；result=REJECTED 时 rejectReason 必填（在服务层校验）。
 */
@Data
public class HandoverVerifyRequest {

    @NotNull(message = "缺少单件ID")
    private Long itemId;

    /** ACCEPTED 接收 / REJECTED 拒收 */
    @NotNull(message = "请选择核验结果")
    private String result;

    private Long targetAreaId;

    private String rejectReason;

    private String operator;
}
