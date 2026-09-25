package com.example.booth.dto;

import lombok.Data;

import java.util.List;

/** 发起交接批次请求 */
@Data
public class BatchCreateRequest {

    /** 待交接卡座编号列表（同批不可重复） */
    private List<String> boothNos;

    /** 目标门店ID（发出后不可修改） */
    private Long toStoreId;

    /** 备注 */
    private String remark;

    /** 发起人 */
    private String operator;
}
