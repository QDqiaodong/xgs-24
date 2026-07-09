package com.example.booth.controller;

import com.example.booth.common.Result;
import com.example.booth.entity.Area;
import com.example.booth.service.AreaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stores/{storeId}/areas")
@RequiredArgsConstructor
public class AreaController {
    
    private final AreaService areaService;
    
    @GetMapping
    public Result<List<Area>> getAreasByStoreId(@PathVariable Long storeId) {
        return Result.success(areaService.getAreasByStoreId(storeId));
    }
    
    @GetMapping("/{areaId}")
    public Result<Area> getAreaById(@PathVariable Long storeId, @PathVariable Long areaId) {
        Area area = areaService.getAreaById(areaId);
        if (area != null && area.getStoreId().equals(storeId)) {
            return Result.success(area);
        }
        return Result.error("区域不存在");
    }
    
    @PostMapping
    public Result<Area> createArea(@PathVariable Long storeId, @RequestBody Area area) {
        return Result.success("创建成功", areaService.createArea(storeId, area));
    }
    
    @PutMapping("/{areaId}")
    public Result<Area> updateArea(@PathVariable Long storeId, @PathVariable Long areaId, @RequestBody Area area) {
        return Result.success("更新成功", areaService.updateArea(storeId, areaId, area));
    }
    
    @DeleteMapping("/{areaId}")
    public Result<Void> deleteArea(@PathVariable Long storeId, @PathVariable Long areaId) {
        areaService.deleteArea(storeId, areaId);
        return Result.success(null);
    }
}
