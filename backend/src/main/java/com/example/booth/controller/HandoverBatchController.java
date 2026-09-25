package com.example.booth.controller;

import com.example.booth.common.Result;
import com.example.booth.dto.HandoverCreateRequest;
import com.example.booth.dto.HandoverVerifyRequest;
import com.example.booth.entity.HandoverBatch;
import com.example.booth.service.HandoverService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/handover-batches")
@RequiredArgsConstructor
public class HandoverBatchController {

    private final HandoverService handoverService;

    /** 批次列表：按来源门店、目标门店、状态筛选 */
    @GetMapping
    public Result<List<HandoverBatch>> list(@RequestParam(required = false) Long fromStoreId,
                                            @RequestParam(required = false) Long toStoreId,
                                            @RequestParam(required = false) String status) {
        return Result.success(handoverService.listBatches(fromStoreId, toStoreId, status));
    }

    /** 批次详情（含单件快照、核验结果、最终去向和时间/操作人） */
    @GetMapping("/{id}")
    public Result<HandoverBatch> detail(@PathVariable Long id) {
        return Result.success(handoverService.getBatchDetail(id));
    }

    /** 调出门店发起（发出）交接批次 */
    @PostMapping
    public Result<HandoverBatch> create(@Valid @RequestBody HandoverCreateRequest request) {
        return Result.success("批次已发出", handoverService.createBatch(request));
    }

    /** 接收门店逐件核验（接收必须带目标区域，拒收必须带原因） */
    @PostMapping("/{id}/items/verify")
    public Result<Map<String, Object>> verify(@PathVariable Long id,
                                              @Valid @RequestBody HandoverVerifyRequest request) {
        boolean closed = handoverService.verifyItem(id, request);
        return Result.success(closed ? "核验成功，批次已收口" : "核验成功",
            Map.of("closed", closed, "batch", handoverService.getBatchDetail(id)));
    }

    /** 调出门店在任何单件被处理前整批撤回 */
    @PostMapping("/{id}/revoke")
    public Result<Void> revoke(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String operator = body != null ? body.get("operator") : null;
        handoverService.revoke(id, operator);
        return Result.success("批次已撤回，卡座已恢复到发起前状态", null);
    }
}
