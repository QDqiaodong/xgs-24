package com.example.booth.service;

import com.example.booth.entity.Area;

import java.util.List;

public interface AreaService {
    List<Area> getAreasByStoreId(Long storeId);
    
    Area getAreaById(Long id);
    
    Area createArea(Long storeId, Area area);
    
    Area updateArea(Long storeId, Long areaId, Area area);
    
    void deleteArea(Long storeId, Long areaId);
}
