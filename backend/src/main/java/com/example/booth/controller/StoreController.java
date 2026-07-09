package com.example.booth.controller;

import com.example.booth.common.Result;
import com.example.booth.entity.Store;
import com.example.booth.service.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stores")
@RequiredArgsConstructor
public class StoreController {
    
    private final StoreService storeService;
    
    @GetMapping
    public Result<List<Store>> getStoreTree() {
        return Result.success(storeService.getStoreTree());
    }
    
    @GetMapping("/all")
    public Result<List<Store>> getAllStores() {
        return Result.success(storeService.getAllStores());
    }
    
    @GetMapping("/{id}")
    public Result<Store> getStoreById(@PathVariable Long id) {
        Store store = storeService.getStoreById(id);
        if (store != null) {
            return Result.success(store);
        }
        return Result.error("门店不存在");
    }
    
    @PostMapping
    public Result<Store> createStore(@RequestBody Store store) {
        return Result.success("创建成功", storeService.createStore(store));
    }
    
    @PutMapping("/{id}")
    public Result<Store> updateStore(@PathVariable Long id, @RequestBody Store store) {
        store.setId(id);
        return Result.success("更新成功", storeService.updateStore(store));
    }
    
    @DeleteMapping("/{id}")
    public Result<Void> deleteStore(@PathVariable Long id) {
        storeService.deleteStore(id);
        return Result.success(null);
    }
}
