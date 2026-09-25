package com.example.booth.service.impl;

import com.example.booth.entity.Booth;
import com.example.booth.common.BusinessException;
import com.example.booth.entity.BoothHandoverLock;
import com.example.booth.mapper.BoothHandoverLockMapper;
import com.example.booth.mapper.BoothMapper;
import com.example.booth.service.BoothService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BoothServiceImpl implements BoothService {
    
    private final BoothMapper boothMapper;
    private final BoothHandoverLockMapper handoverLockMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    
    private static final String DIMENSIONS_CACHE_KEY = "booth:dimensions";
    private static final long DIMENSIONS_CACHE_TTL = 604800;
    
    private static final List<String> DEFAULT_DIMENSIONS = Arrays.asList(
        "100cm x 50cm x 70cm",
        "120cm x 60cm x 75cm",
        "150cm x 70cm x 80cm",
        "80cm x 45cm x 65cm",
        "180cm x 80cm x 85cm"
    );
    
    @Override
    public List<Booth> getBooths(Long storeId, String keyword, String status) {
        return boothMapper.selectWithNames(storeId, keyword, status);
    }
    
    @Override
    public Booth getBoothById(Long id) {
        return boothMapper.selectDetailById(id);
    }
    
    @Override
    public Booth getBoothByNo(String boothNo) {
        return boothMapper.selectByBoothNo(boothNo);
    }
    
    @Override
    public Booth createBooth(Booth booth) {
        booth.setInitialStoreId(booth.getCurrentStoreId());
        booth.setInitialAreaId(booth.getCurrentAreaId());
        if (booth.getStatus() == null || booth.getStatus().isBlank()) {
            booth.setStatus("IN_USE");
        }
        boothMapper.insert(booth);
        return booth;
    }

    @Override
    public Booth updateBooth(Long id, Booth booth) {
        Booth existing = boothMapper.selectById(id);
        if (existing != null) {
            // 卡座处于未结束交接批次时，位置与状态由批次流程控制，禁止直接改动
            BoothHandoverLock lock = handoverLockMapper.selectById(id);
            if (lock != null) {
                throw new BusinessException("该卡座正在交接批次中，批次结束前不能修改");
            }
            booth.setId(id);
            booth.setInitialStoreId(existing.getInitialStoreId());
            booth.setInitialAreaId(existing.getInitialAreaId());
            if (booth.getStatus() == null || booth.getStatus().isBlank()) {
                booth.setStatus(existing.getStatus() != null ? existing.getStatus() : "IN_USE");
            }
            boothMapper.updateById(booth);
        }
        return booth;
    }

    @Override
    public void deleteBooth(Long id) {
        Booth booth = boothMapper.selectById(id);
        if (booth != null) {
            BoothHandoverLock lock = handoverLockMapper.selectById(id);
            if (lock != null) {
                throw new BusinessException("该卡座正在交接批次中，批次结束前不能删除");
            }
            booth.setIsDeleted(1);
            boothMapper.updateById(booth);
        }
    }
    
    @Override
    public int countByStoreId(Long storeId) {
        return boothMapper.countByStoreId(storeId);
    }
    
    @Override
    public List<String> getDimensionsList() {
        try {
            String cached = redisTemplate.opsForValue().get(DIMENSIONS_CACHE_KEY);
            if (cached != null) {
                try {
                    return objectMapper.readValue(cached, new TypeReference<List<String>>() {});
                } catch (JsonProcessingException e) {
                    redisTemplate.delete(DIMENSIONS_CACHE_KEY);
                }
            }

            try {
                redisTemplate.opsForValue().set(DIMENSIONS_CACHE_KEY,
                    objectMapper.writeValueAsString(DEFAULT_DIMENSIONS), DIMENSIONS_CACHE_TTL);
            } catch (Exception e) {
                // Redis 不可用时不影响尺寸规格接口
            }
        } catch (Exception e) {
            // Redis 连接异常时降级返回内置规格
        }

        return DEFAULT_DIMENSIONS;
    }
}
