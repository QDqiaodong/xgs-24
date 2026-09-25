package com.example.booth.service;

import com.example.booth.dto.BatchCreateRequest;
import com.example.booth.dto.ItemVerifyRequest;
import com.example.booth.entity.HandoverBatch;
import com.example.booth.entity.HandoverItem;

import java.util.List;

public interface HandoverService {

    /** 发起批次（草稿 PENDING）：锁定校验卡座，保存来源门店/区域/状态快照。 */
    HandoverBatch createBatch(BatchCreateRequest request);

    /** 发出批次：PENDING -> IN_TRANSIT，之后不可增删卡座或改目标门店。 */
    HandoverBatch issueBatch(Long batchId, String operator);

    /**
     * 整批撤回：仅在 PENDING，或 IN_TRANSIT 且尚无任何单件被处理时允许；
     * 原子恢复所有卡座到发起前状态（释放占用）。
     */
    void withdrawBatch(Long batchId, String operator);

    /**
     * 单件核验（接收/拒收）。
     * 并发下同一件只有第一次提交能落库，后来者收到 409 冲突并应刷新最新结果；
     * 最后一件处理完时批次原子收口，与撤回并发互斥。
     */
    HandoverBatch verifyItem(ItemVerifyRequest request);

    /** 批次列表：按来源门店、目标门店、状态筛选。 */
    List<HandoverBatch> listBatches(Long fromStoreId, Long toStoreId, String status);

    /** 批次详情：含全部单件的快照、核验结果、时间与操作人。 */
    HandoverBatch getBatchDetail(Long batchId);

    /** 单件追溯：某卡座参与过的批次单件及处理结果。 */
    List<HandoverItem> getItemsByBoothNo(String boothNo);
}
