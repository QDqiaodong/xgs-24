package com.example.booth.service;

import com.example.booth.entity.Booth;

import java.util.List;

public interface BoothService {
    List<Booth> getBooths(Long storeId, String keyword, String status);
    
    Booth getBoothById(Long id);
    
    Booth getBoothByNo(String boothNo);
    
    Booth createBooth(Booth booth);
    
    Booth updateBooth(Long id, Booth booth);
    
    void deleteBooth(Long id);
    
    int countByStoreId(Long storeId);
    
    List<String> getDimensionsList();
}
