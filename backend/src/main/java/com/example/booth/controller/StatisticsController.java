package com.example.booth.controller;

import com.example.booth.common.Result;
import com.example.booth.service.TransferService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {
    
    private final TransferService transferService;
    
    @GetMapping("/overview")
    public Result<Map<String, Object>> getOverviewStatistics() {
        return Result.success(transferService.getOverviewStatistics());
    }
    
    @GetMapping("/store-assets")
    public Result<List<Map<String, Object>>> getStoreAssetStatistics() {
        return Result.success(transferService.getStoreAssetStatistics());
    }
}
