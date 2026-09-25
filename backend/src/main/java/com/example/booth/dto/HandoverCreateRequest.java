package com.example.booth.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 发起交接批次请求。
 */
@Data
public class HandoverCreateRequest {

    @NotEmpty(message = "至少选择一件卡座")
    private List<Long> boothIds;

    @NotNull(message = "请选择目标门店")
    private Long toStoreId;

    /** 发起人 */
    private String operator;

    private String remark;
}
