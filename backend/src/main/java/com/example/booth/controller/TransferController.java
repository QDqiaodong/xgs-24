package com.example.booth.controller;

import com.example.booth.common.Result;
import com.example.booth.entity.TransferRecord;
import com.example.booth.service.TransferService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class TransferController {
    
    private final TransferService transferService;
    
    @GetMapping
    public Result<List<TransferRecord>> getAllTransferRecords() {
        return Result.success(transferService.getAllTransferRecords());
    }
    
    @GetMapping("/booth/{boothNo}")
    public Result<List<TransferRecord>> getTransferHistoryByBoothNo(@PathVariable String boothNo) {
        return Result.success(transferService.getTransferHistoryByBoothNo(boothNo));
    }
    
    @GetMapping("/store/{storeId}")
    public Result<List<TransferRecord>> getTransferRecordsByStoreId(@PathVariable Long storeId) {
        return Result.success(transferService.getTransferRecordsByStoreId(storeId));
    }
    
    @PostMapping
    public Result<TransferRecord> createTransfer(@RequestBody TransferRecord record) {
        return Result.success("调配成功", transferService.createTransfer(record));
    }
    
    @PostMapping("/batch")
    public Result<Void> batchTransfer(@RequestBody Map<String, Object> params) {
        @SuppressWarnings("unchecked")
        List<String> boothNos = (List<String>) params.get("boothNos");
        Long toStoreId = ((Number) params.get("toStoreId")).longValue();
        Long toAreaId = params.get("toAreaId") != null ? ((Number) params.get("toAreaId")).longValue() : null;
        String remark = (String) params.get("remark");
        String operator = (String) params.get("operator");
        
        transferService.batchTransfer(boothNos, toStoreId, toAreaId, remark, operator);
        return Result.success(null);
    }
}
