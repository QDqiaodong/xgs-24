package com.example.booth.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.booth.common.BusinessException;
import com.example.booth.entity.Booth;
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
    public List<Booth> getBooths(Long storeId, String keyword) {
        return boothMapper.selectWithNames(storeId, keyword);
    }

    @Override
    public Booth getBoothById(Long id) {
        return boothMapper.selectById(id);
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
            booth.setStatus(Booth.STATUS_IN_USE);
        }
        booth.setActiveBatchId(null);
        boothMapper.insert(booth);
        return booth;
    }

    @Override
    public Booth updateBooth(Long id, Booth booth) {
        Booth existing = boothMapper.selectById(id);
        if (existing != null) {
            // 批次处理期间禁止改动卡座位置/状态，避免与批次快照、核验去向冲突
            if (existing.getActiveBatchId() != null) {
                boolean locationChanged =
                    !safeEquals(existing.getCurrentStoreId(), booth.getCurrentStoreId())
                    || !safeEquals(existing.getCurrentAreaId(), booth.getCurrentAreaId())
                    || (booth.getStatus() != null && !booth.getStatus().equals(existing.getStatus()));
                if (locationChanged) {
                    throw new BusinessException("卡座已加入交接批次，处理完成前不能修改位置或状态");
                }
            }
            booth.setId(id);
            booth.setInitialStoreId(existing.getInitialStoreId());
            booth.setInitialAreaId(existing.getInitialAreaId());
            booth.setActiveBatchId(existing.getActiveBatchId());
            if (booth.getStatus() == null || booth.getStatus().isBlank()) {
                booth.setStatus(existing.getStatus() != null ? existing.getStatus() : Booth.STATUS_IN_USE);
            }
            boothMapper.updateById(booth);
        }
        return booth;
    }

    @Override
    public void deleteBooth(Long id) {
        Booth booth = boothMapper.selectById(id);
        if (booth != null) {
            if (booth.getActiveBatchId() != null) {
                throw new BusinessException("卡座已加入交接批次，不能删除");
            }
            int changed = boothMapper.update(null, new LambdaUpdateWrapper<Booth>()
                .eq(Booth::getId, id)
                .isNull(Booth::getActiveBatchId)
                .set(Booth::getIsDeleted, 1));
            if (changed == 0) {
                throw BusinessException.conflict("卡座状态已变化，删除失败，请刷新后重试");
            }
        }
    }

    @Override
    public int countByStoreId(Long storeId) {
        return boothMapper.countByStoreId(storeId);
    }

    @Override
    public List<String> getDimensionsList() {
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
        } catch (JsonProcessingException e) {
            // ignore
        }

        return DEFAULT_DIMENSIONS;
    }

    private boolean safeEquals(Object a, Object b) {
        return a == null ? b == null : a.equals(b);
    }
}
