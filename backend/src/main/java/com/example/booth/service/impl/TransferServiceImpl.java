package com.example.booth.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.booth.common.BusinessException;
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
            ensureTransferable(booth);
            record.setFromStoreId(booth.getCurrentStoreId());
            record.setFromAreaId(booth.getCurrentAreaId());
            record.setTransferDate(record.getTransferDate() != null ? record.getTransferDate() : LocalDate.now());

            transferRecordMapper.insert(record);

            // 条件更新：必须仍未被交接批次占用，防止与批次并发导致卡座去向不一致
            int changed = boothMapper.update(null, new LambdaUpdateWrapper<Booth>()
                    .eq(Booth::getId, booth.getId())
                    .isNull(Booth::getActiveBatchId)
                    .set(Booth::getCurrentStoreId, record.getToStoreId())
                    .set(Booth::getCurrentAreaId, record.getToAreaId()));
            if (changed == 0) {
                throw BusinessException.conflict("卡座已加入交接批次，单件调配失败，请刷新后重试");
            }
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
        if (boothNos == null || boothNos.isEmpty()) {
            return;
        }
        // 先整体校验：任何一件被批次占用/维修/停用都不执行，保持“整组调配”的原子预期
        List<Booth> locked = boothMapper.selectByBoothNosForUpdate(boothNos);
        Map<String, Booth> byNo = locked.stream().collect(Collectors.toMap(Booth::getBoothNo, b -> b));
        for (String boothNo : boothNos) {
            Booth booth = byNo.get(boothNo);
            if (booth == null) {
                throw new BusinessException("卡座 " + boothNo + " 不存在");
            }
            ensureTransferable(booth);
        }

        for (String boothNo : boothNos) {
            Booth booth = byNo.get(boothNo);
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

            boothMapper.update(null, new LambdaUpdateWrapper<Booth>()
                    .eq(Booth::getId, booth.getId())
                    .isNull(Booth::getActiveBatchId)
                    .set(Booth::getCurrentStoreId, toStoreId)
                    .set(Booth::getCurrentAreaId, toAreaId));
        }
    }

    /** 单件/批量旧调配通道的卡座准入校验：批次占用中、维修中、已停用均不可调配。 */
    private void ensureTransferable(Booth booth) {
        if (booth.getActiveBatchId() != null) {
            throw new BusinessException("卡座 " + booth.getBoothNo() + " 已在交接批次中，不能再发起单件调配");
        }
        if (Booth.STATUS_UNDER_REPAIR.equals(booth.getStatus())) {
            throw new BusinessException("卡座 " + booth.getBoothNo() + " 正在维修，不能调配");
        }
        if (Booth.STATUS_DEACTIVATED.equals(booth.getStatus())) {
            throw new BusinessException("卡座 " + booth.getBoothNo() + " 已停用，不能调配");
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
