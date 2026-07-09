package com.example.booth.service.impl;

import com.example.booth.entity.Area;
import com.example.booth.mapper.AreaMapper;
import com.example.booth.service.AreaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AreaServiceImpl implements AreaService {
    
    private final AreaMapper areaMapper;
    private final StringRedisTemplate redisTemplate;
    
    private static final String STORE_TREE_CACHE_KEY = "store:tree";
    
    @Override
    public List<Area> getAreasByStoreId(Long storeId) {
        return areaMapper.selectByStoreId(storeId);
    }
    
    @Override
    public Area getAreaById(Long id) {
        return areaMapper.selectById(id);
    }
    
    @Override
    public Area createArea(Long storeId, Area area) {
        area.setStoreId(storeId);
        areaMapper.insert(area);
        redisTemplate.delete(STORE_TREE_CACHE_KEY);
        return area;
    }
    
    @Override
    public Area updateArea(Long storeId, Long areaId, Area area) {
        Area existing = areaMapper.selectById(areaId);
        if (existing != null && existing.getStoreId().equals(storeId)) {
            area.setId(areaId);
            area.setStoreId(storeId);
            areaMapper.updateById(area);
            redisTemplate.delete(STORE_TREE_CACHE_KEY);
        }
        return area;
    }
    
    @Override
    public void deleteArea(Long storeId, Long areaId) {
        Area area = areaMapper.selectById(areaId);
        if (area != null && area.getStoreId().equals(storeId)) {
            area.setIsDeleted(1);
            areaMapper.updateById(area);
            redisTemplate.delete(STORE_TREE_CACHE_KEY);
        }
    }
}
