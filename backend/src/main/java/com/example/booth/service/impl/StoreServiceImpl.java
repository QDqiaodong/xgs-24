package com.example.booth.service.impl;

import com.example.booth.entity.Area;
import com.example.booth.entity.Store;
import com.example.booth.mapper.AreaMapper;
import com.example.booth.mapper.StoreMapper;
import com.example.booth.service.StoreService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StoreServiceImpl implements StoreService {
    
    private final StoreMapper storeMapper;
    private final AreaMapper areaMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    
    private static final String STORE_TREE_CACHE_KEY = "store:tree";
    private static final long CACHE_TTL_SECONDS = 3600;
    
    @Override
    public List<Store> getStoreTree() {
        String cached = redisTemplate.opsForValue().get(STORE_TREE_CACHE_KEY);
        if (cached != null) {
            try {
                return objectMapper.readValue(cached, 
                    objectMapper.getTypeFactory().constructCollectionType(List.class, Store.class));
            } catch (JsonProcessingException e) {
                redisTemplate.delete(STORE_TREE_CACHE_KEY);
            }
        }
        
        List<Store> stores = storeMapper.selectAllWithAreas();
        List<Area> allAreas = areaMapper.selectList(null);
        
        Map<Long, List<Area>> areaMap = allAreas.stream()
            .filter(a -> a.getIsDeleted() == 0)
            .collect(Collectors.groupingBy(Area::getStoreId));
        
        Map<Long, List<Store>> storeMap = stores.stream()
            .collect(Collectors.groupingBy(Store::getParentId));
        
        stores.forEach(store -> {
            store.setAreas(areaMap.getOrDefault(store.getId(), new ArrayList<>()));
            store.setChildren(storeMap.getOrDefault(store.getId(), new ArrayList<>()));
        });
        
        List<Store> result = storeMap.getOrDefault(0L, new ArrayList<>());
        
        try {
            redisTemplate.opsForValue().set(STORE_TREE_CACHE_KEY, 
                objectMapper.writeValueAsString(result), CACHE_TTL_SECONDS);
        } catch (JsonProcessingException e) {
            // ignore
        }
        
        return result;
    }
    
    @Override
    public Store getStoreById(Long id) {
        return storeMapper.selectById(id);
    }
    
    @Override
    public Store createStore(Store store) {
        storeMapper.insert(store);
        redisTemplate.delete(STORE_TREE_CACHE_KEY);
        return store;
    }
    
    @Override
    public Store updateStore(Store store) {
        storeMapper.updateById(store);
        redisTemplate.delete(STORE_TREE_CACHE_KEY);
        return store;
    }
    
    @Override
    public void deleteStore(Long id) {
        Store store = storeMapper.selectById(id);
        if (store != null) {
            store.setIsDeleted(1);
            storeMapper.updateById(store);
            redisTemplate.delete(STORE_TREE_CACHE_KEY);
        }
    }
    
    @Override
    public List<Store> getAllStores() {
        return storeMapper.selectList(null);
    }
}
