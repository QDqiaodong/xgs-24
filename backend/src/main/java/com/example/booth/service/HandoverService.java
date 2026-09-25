package com.example.booth.service;

import com.example.booth.dto.HandoverCreateRequest;
import com.example.booth.dto.HandoverVerifyRequest;
import com.example.booth.entity.HandoverBatch;

import java.util.List;

public interface HandoverService {

    /** 发起（发出）交接批次 */
    HandoverBatch createBatch(HandoverCreateRequest request);

    /** 批次列表，可按来源门店、目标门店、状态筛选 */
    List<HandoverBatch> listBatches(Long fromStoreId, Long toStoreId, String status);

    /** 批次详情（含每件快照、核验结果与最终去向） */
    HandoverBatch getBatchDetail(Long id);

    /**
     * 逐件核验。整个批次共享行锁以串行化核验/撤回/收口；
     * 单件条件更新保证同一件并发提交只有第一次生效。
     * 返回 true 表示本件处理后批次已收口。
     */
    boolean verifyItem(Long batchId, HandoverVerifyRequest request);

    /** 接收方尚未处理任何单件前，调出方整批撤回并恢复卡座状态 */
    void revoke(Long batchId, String operator);
}
