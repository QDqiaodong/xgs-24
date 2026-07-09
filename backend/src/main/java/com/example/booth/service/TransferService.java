package com.example.booth.service;

import com.example.booth.entity.TransferRecord;

import java.util.List;
import java.util.Map;

public interface TransferService {
    TransferRecord createTransfer(TransferRecord record);
    
    List<TransferRecord> getTransferHistoryByBoothNo(String boothNo);
    
    List<TransferRecord> getTransferRecordsByStoreId(Long storeId);
    
    List<TransferRecord> getAllTransferRecords();
    
    void batchTransfer(List<String> boothNos, Long toStoreId, Long toAreaId, String remark, String operator);
    
    Map<String, Object> getOverviewStatistics();
    
    List<Map<String, Object>> getStoreAssetStatistics();
}
