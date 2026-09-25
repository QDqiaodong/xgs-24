package com.example.booth.controller;

import com.example.booth.common.Result;
import com.example.booth.entity.Booth;
import com.example.booth.service.BoothService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/booths")
@RequiredArgsConstructor
public class BoothController {
    
    private final BoothService boothService;
    
    @GetMapping
    public Result<List<Booth>> getBooths(
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return Result.success(boothService.getBooths(storeId, keyword, status));
    }
    
    @GetMapping("/{id}")
    public Result<Booth> getBoothById(@PathVariable Long id) {
        Booth booth = boothService.getBoothById(id);
        if (booth != null) {
            return Result.success(booth);
        }
        return Result.error("卡座不存在");
    }
    
    @GetMapping("/by-no/{boothNo}")
    public Result<Booth> getBoothByNo(@PathVariable String boothNo) {
        Booth booth = boothService.getBoothByNo(boothNo);
        if (booth != null) {
            return Result.success(booth);
        }
        return Result.error("卡座不存在");
    }
    
    @GetMapping("/dimensions")
    public Result<List<String>> getDimensionsList() {
        return Result.success(boothService.getDimensionsList());
    }
    
    @PostMapping
    public Result<Booth> createBooth(@RequestBody Booth booth) {
        return Result.success("创建成功", boothService.createBooth(booth));
    }
    
    @PutMapping("/{id}")
    public Result<Booth> updateBooth(@PathVariable Long id, @RequestBody Booth booth) {
        return Result.success("更新成功", boothService.updateBooth(id, booth));
    }
    
    @DeleteMapping("/{id}")
    public Result<Void> deleteBooth(@PathVariable Long id) {
        boothService.deleteBooth(id);
        return Result.success(null);
    }
}
