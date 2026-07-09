package com.example.booth.service.impl;

import com.example.booth.entity.Booth;
import com.example.booth.entity.Store;
import com.example.booth.entity.TransferRecord;
import com.example.booth.mapper.BoothMapper;
import com.example.booth.mapper.StoreMapper;
import com.example.booth.mapper.TransferRecordMapper;
import com.example.booth.service.TransferService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransferServiceImpl implements TransferService {
    
    private final TransferRecordMapper transferRecordMapper;
    private final BoothMapper boothMapper;
    private final StoreMapper storeMapper;
    
    @Override
    @Transactional
    public TransferRecord createTransfer(TransferRecord record) {
        Booth booth = boothMapper.selectByBoothNo(record.getBoothNo());
        if (booth != null) {
            record.setFromStoreId(booth.getCurrentStoreId());
            record.setFromAreaId(booth.getCurrentAreaId());
            record.setTransferDate(record.getTransferDate() != null ? record.getTransferDate() : LocalDate.now());
            
            transferRecordMapper.insert(record);
            
            booth.setCurrentStoreId(record.getToStoreId());
            booth.setCurrentAreaId(record.getToAreaId());
            boothMapper.updateById(booth);
        }
        return record;
    }
    
    @Override
    public List<TransferRecord> getTransferHistoryByBoothNo(String boothNo) {
        return transferRecordMapper.selectWithNames(boothNo, null);
    }
    
    @Override
    public List<TransferRecord> getTransferRecordsByStoreId(Long storeId) {
        return transferRecordMapper.selectWithNames(null, storeId);
    }
    
    @Override
    public List<TransferRecord> getAllTransferRecords() {
        return transferRecordMapper.selectWithNames(null, null);
    }
    
    @Override
    @Transactional
    public void batchTransfer(List<String> boothNos, Long toStoreId, Long toAreaId, String remark, String operator) {
        for (String boothNo : boothNos) {
            Booth booth = boothMapper.selectByBoothNo(boothNo);
            if (booth != null) {
                TransferRecord record = new TransferRecord();
                record.setBoothNo(boothNo);
                record.setFromStoreId(booth.getCurrentStoreId());
                record.setFromAreaId(booth.getCurrentAreaId());
                record.setToStoreId(toStoreId);
                record.setToAreaId(toAreaId);
                record.setTransferDate(LocalDate.now());
                record.setRemark(remark);
                record.setOperator(operator != null ? operator : "admin");
                
                transferRecordMapper.insert(record);
                
                booth.setCurrentStoreId(toStoreId);
                booth.setCurrentAreaId(toAreaId);
                boothMapper.updateById(booth);
            }
        }
    }
    
    @Override
    public Map<String, Object> getOverviewStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        List<Booth> allBooths = boothMapper.selectList(null);
        long totalBooths = allBooths.stream().filter(b -> b.getIsDeleted() == 0).count();
        
        List<TransferRecord> allTransfers = transferRecordMapper.selectList(null);
        long totalTransfers = allTransfers.size();
        
        List<Store> allStores = storeMapper.selectList(null);
        long totalStores = allStores.stream().filter(s -> s.getIsDeleted() == 0).count();
        
        stats.put("totalBooths", totalBooths);
        stats.put("totalTransfers", totalTransfers);
        stats.put("totalStores", totalStores);
        
        Map<String, Long> materialStats = allBooths.stream()
            .filter(b -> b.getIsDeleted() == 0 && b.getMaterial() != null)
            .collect(Collectors.groupingBy(Booth::getMaterial, Collectors.counting()));
        stats.put("materialStats", materialStats);
        
        return stats;
    }
    
    @Override
    public List<Map<String, Object>> getStoreAssetStatistics() {
        List<Store> stores = storeMapper.selectList(null);
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (Store store : stores) {
            if (store.getIsDeleted() == 0) {
                int count = boothMapper.countByStoreId(store.getId());
                Map<String, Object> item = new HashMap<>();
                item.put("storeId", store.getId());
                item.put("storeName", store.getStoreName());
                item.put("storeCode", store.getStoreCode());
                item.put("boothCount", count);
                result.add(item);
            }
        }
        
        return result;
    }
}
