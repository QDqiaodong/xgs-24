package com.example.booth.controller;

import com.example.booth.common.Result;
import com.example.booth.dto.BatchCreateRequest;
import com.example.booth.dto.ItemVerifyRequest;
import com.example.booth.entity.HandoverBatch;
import com.example.booth.entity.HandoverItem;
import com.example.booth.service.HandoverService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/handover-batches")
@RequiredArgsConstructor
public class HandoverBatchController {

    private final HandoverService handoverService;

    /** 批次列表：来源门店/目标门店/状态筛选 */
    @GetMapping
    public Result<List<HandoverBatch>> list(
            @RequestParam(required = false) Long fromStoreId,
            @RequestParam(required = false) Long toStoreId,
            @RequestParam(required = false) String status) {
        return Result.success(handoverService.listBatches(fromStoreId, toStoreId, status));
    }

    /** 批次详情（含逐件快照、核验结果与时间线） */
    @GetMapping("/{batchId}")
    public Result<HandoverBatch> detail(@PathVariable Long batchId) {
        return Result.success(handoverService.getBatchDetail(batchId));
    }

    /** 发起批次（保存每件卡座来源门店/区域/状态快照） */
    @PostMapping
    public Result<HandoverBatch> create(@RequestBody BatchCreateRequest request) {
        return Result.success("批次已创建", handoverService.createBatch(request));
    }

    /** 发出批次：发出后调出方不能再增删卡座或改目标门店 */
    @PostMapping("/{batchId}/issue")
    public Result<HandoverBatch> issue(@PathVariable Long batchId,
                                       @RequestBody(required = false) OperatorRequest body) {
        String operator = body != null ? body.getOperator() : null;
        return Result.success("批次已发出", handoverService.issueBatch(batchId, operator));
    }

    /** 整批撤回：接收方未处理任何单件前可撤回，恢复所有卡座到发起前状态 */
    @PostMapping("/{batchId}/withdraw")
    public Result<Void> withdraw(@PathVariable Long batchId,
                                 @RequestBody(required = false) OperatorRequest body) {
        String operator = body != null ? body.getOperator() : null;
        handoverService.withdrawBatch(batchId, operator);
        return Result.success("批次已撤回", null);
    }

    /** 单件核验：确认接收（选目标区域）或拒收（填原因），最后一件处理完自动收口 */
    @PostMapping("/{batchId}/items/{itemId}/verify")
    public Result<HandoverBatch> verify(@PathVariable Long batchId,
                                        @PathVariable Long itemId,
                                        @RequestBody ItemVerifyRequest request) {
        request.setBatchId(batchId);
        request.setItemId(itemId);
        return Result.success("核验成功", handoverService.verifyItem(request));
    }

    /** 单件追溯：查看卡座所属交接批次与处理结果 */
    @GetMapping("/items/by-booth/{boothNo}")
    public Result<List<HandoverItem>> itemsByBooth(@PathVariable String boothNo)
    {
        return Result.success(handoverService.getItemsByBoothNo(boothNo));
    }

    /** 操作人请求体（发出/撤回） */
    @lombok.Data
    public static class OperatorRequest {
        private String operator;
    }
}
