package com.example.booth.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.booth.common.BusinessException;
import com.example.booth.dto.BatchCreateRequest;
import com.example.booth.dto.ItemVerifyRequest;
import com.example.booth.entity.Area;
import com.example.booth.entity.Booth;
import com.example.booth.entity.HandoverBatch;
import com.example.booth.entity.HandoverItem;
import com.example.booth.entity.Store;
import com.example.booth.entity.TransferRecord;
import com.example.booth.mapper.AreaMapper;
import com.example.booth.mapper.BoothMapper;
import com.example.booth.mapper.HandoverBatchMapper;
import com.example.booth.mapper.HandoverItemMapper;
import com.example.booth.mapper.StoreMapper;
import com.example.booth.mapper.TransferRecordMapper;
import com.example.booth.service.HandoverService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HandoverServiceImpl implements HandoverService {

    private final HandoverBatchMapper batchMapper;
    private final HandoverItemMapper itemMapper;
    private final BoothMapper boothMapper;
    private final StoreMapper storeMapper;
    private final AreaMapper areaMapper;
    private final TransferRecordMapper transferRecordMapper;

    private static final DateTimeFormatter BATCH_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HandoverBatch createBatch(BatchCreateRequest request) {
        List<String> boothNos = request.getBoothNos();
        if (boothNos == null || boothNos.isEmpty()) {
            throw new BusinessException("请至少选择一件卡座");
        }
        if (request.getToStoreId() == null) {
            throw new BusinessException("请选择目标门店");
        }
        String operator = normalizeOperator(request.getOperator());

        // 同一批次不能出现重复编号
        Set<String> distinctNos = new HashSet<>(boothNos);
        if (distinctNos.size() != boothNos.size()) {
            throw new BusinessException("同一批次不能出现重复卡座编号");
        }

        Store toStore = storeMapper.selectById(request.getToStoreId());
        if (toStore == null || (toStore.getIsDeleted() != null && toStore.getIsDeleted() == 1)) {
            throw new BusinessException("目标门店不存在");
        }

        // 锁定本次涉及的卡座行后再做占用/状态校验，并发发起下由行锁串行化
        List<Booth> booths = boothMapper.selectByBoothNosForUpdate(new ArrayList<>(distinctNos));
        if (booths.size() != distinctNos.size()) {
            throw new BusinessException("部分卡座不存在，无法发起批次");
        }

        Long fromStoreId = null;
        for (Booth booth : booths) {
            if (booth.getActiveBatchId() != null) {
                throw new BusinessException("卡座 " + booth.getBoothNo() + " 已属于其他未结束批次，不能加入");
            }
            if (Booth.STATUS_UNDER_REPAIR.equals(booth.getStatus())) {
                throw new BusinessException("卡座 " + booth.getBoothNo() + " 正在维修，不能加入批次");
            }
            if (Booth.STATUS_DEACTIVATED.equals(booth.getStatus())) {
                throw new BusinessException("卡座 " + booth.getBoothNo() + " 已停用，不能加入批次");
            }
            if (fromStoreId == null) {
                fromStoreId = booth.getCurrentStoreId();
            } else if (!fromStoreId.equals(booth.getCurrentStoreId())) {
                throw new BusinessException("同一批次的卡座必须来自同一家门店：" + booth.getBoothNo()
                        + " 当前属于其他门店");
            }
        }
        if (fromStoreId.equals(request.getToStoreId())) {
            throw new BusinessException("目标门店不能与来源门店相同");
        }

        HandoverBatch batch = new HandoverBatch();
        batch.setBatchNo(generateBatchNo());
        batch.setFromStoreId(fromStoreId);
        batch.setToStoreId(request.getToStoreId());
        batch.setStatus(HandoverBatch.STATUS_PENDING);
        batch.setTotalCount(booths.size());
        batch.setProcessedCount(0);
        batch.setAcceptedCount(0);
        batch.setRejectedCount(0);
        batch.setRemark(request.getRemark());
        batch.setInitiatedBy(operator);
        batch.setInitiatedAt(LocalDateTime.now());

        try {
            batchMapper.insert(batch);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("批次编号冲突，请重试");
        }

        // 保存每件卡座的来源门店、来源区域、发起时状态快照，并占用卡座
        for (Booth booth : booths) {
            HandoverItem item = new HandoverItem();
            item.setBatchId(batch.getId());
            item.setBoothId(booth.getId());
            item.setBoothNo(booth.getBoothNo());
            item.setFromStoreId(booth.getCurrentStoreId());
            item.setFromAreaId(booth.getCurrentAreaId());
            item.setBoothStatusSnapshot(
                    booth.getStatus() != null ? booth.getStatus() : Booth.STATUS_IN_USE);
            item.setItemVersion(0);
            itemMapper.insert(item);

            booth.setActiveBatchId(batch.getId());
            boothMapper.updateById(booth);
        }

        return getBatchDetail(batch.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HandoverBatch issueBatch(Long batchId, String operator) {
        HandoverBatch batch = batchMapper.selectByIdForUpdate(batchId);
        if (batch == null) {
            throw new BusinessException("批次不存在");
        }
        if (!HandoverBatch.STATUS_PENDING.equals(batch.getStatus())) {
            throw BusinessException.conflict("批次已发出或已结束，不能重复发出");
        }

        batch.setStatus(HandoverBatch.STATUS_IN_TRANSIT);
        batch.setIssuedBy(normalizeOperator(operator));
        batch.setIssuedAt(LocalDateTime.now());
        batchMapper.updateById(batch);

        return getBatchDetail(batchId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawBatch(Long batchId, String operator) {
        // 先锁批次行，再锁该批单件：与核验接口保持相同加锁顺序，杜绝互相死锁
        HandoverBatch batch = batchMapper.selectByIdForUpdate(batchId);
        if (batch == null) {
            throw new BusinessException("批次不存在");
        }
        if (HandoverBatch.STATUS_CLOSED.equals(batch.getStatus())) {
            throw BusinessException.conflict("批次已收口，不能撤回");
        }
        if (HandoverBatch.STATUS_WITHDRAWN.equals(batch.getStatus())) {
            throw BusinessException.conflict("批次已撤回，请勿重复操作");
        }

        List<HandoverItem> items = itemMapper.selectByBatchIdForUpdate(batchId);
        if (HandoverBatch.STATUS_IN_TRANSIT.equals(batch.getStatus())) {
            // 接收方已处理过任何单件后，不能再整批撤回
            boolean anyProcessed = items.stream().anyMatch(i -> i.getResult() != null);
            if (anyProcessed) {
                throw BusinessException.conflict("接收方已开始核验，不能整批撤回");
            }
        }

        // 恢复所有卡座到发起前状态：仅释放占用（卡座位置本就未变）
        List<Booth> booths = lockBoothsByItems(items);
        for (Booth booth : booths) {
            if (!batchId.equals(booth.getActiveBatchId())) {
                throw BusinessException.conflict("卡座占用状态已变化，请刷新后重试");
            }
        }
        releaseBooths(booths, batchId);

        batch.setStatus(HandoverBatch.STATUS_WITHDRAWN);
        batch.setWithdrawnBy(normalizeOperator(operator));
        batch.setWithdrawnAt(LocalDateTime.now());
        batchMapper.updateById(batch);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HandoverBatch verifyItem(ItemVerifyRequest request) {
        if (request.getItemId() == null) {
            throw new BusinessException("缺少单件标识");
        }
        if (request.getBatchId() == null) {
            throw new BusinessException("缺少批次标识");
        }
        boolean accepted = HandoverItem.RESULT_ACCEPTED.equals(request.getResult());
        boolean rejected = HandoverItem.RESULT_REJECTED.equals(request.getResult());
        if (!accepted && !rejected) {
            throw new BusinessException("核验结果只能是接收或拒收");
        }
        String operator = normalizeOperator(request.getOperator());

        // 固定加锁顺序：先批次后单件再卡座，撤回/收口并发下互斥推进
        HandoverBatch batch = batchMapper.selectByIdForUpdate(request.getBatchId());
        if (batch == null) {
            throw new BusinessException("批次不存在");
        }
        if (!request.getBatchId().equals(batch.getId())) {
            throw new BusinessException("批次与单件不匹配");
        }
        if (HandoverBatch.STATUS_WITHDRAWN.equals(batch.getStatus())) {
            throw BusinessException.conflict("批次已被撤回，不能核验，请刷新批次详情");
        }
        if (HandoverBatch.STATUS_CLOSED.equals(batch.getStatus())) {
            throw BusinessException.conflict("批次已收口，单件已全部处理，请刷新最新结果");
        }
        if (!HandoverBatch.STATUS_IN_TRANSIT.equals(batch.getStatus())) {
            throw BusinessException.conflict("批次尚未发出，不能核验");
        }

        HandoverItem item = itemMapper.selectByIdForUpdate(request.getItemId());
        if (item == null || !request.getBatchId().equals(item.getBatchId())) {
            throw new BusinessException("单件不存在或不属于该批次");
        }
        // 已处理过的单件不能再次提交：并发下由行锁保证只有第一次提交落库
        if (item.getResult() != null) {
            throw BusinessException.conflict("该单件已被" + item.getVerifiedBy()
                    + "处理（" + resultText(item.getResult()) + "），请刷新查看最新结果");
        }

        Booth booth = boothMapper.selectById(item.getBoothId());
        if (booth == null || booth.getIsDeleted() == 1) {
            throw new BusinessException("卡座不存在或已删除，无法核验");
        }

        Long finalStoreId;
        Long finalAreaId;
        LocalDateTime now = LocalDateTime.now();

        if (accepted) {
            if (request.getToAreaId() == null) {
                throw new BusinessException("确认接收时必须选择目标区域");
            }
            Area area = areaMapper.selectById(request.getToAreaId());
            if (area == null || (area.getIsDeleted() != null && area.getIsDeleted() == 1)
                    || !batch.getToStoreId().equals(area.getStoreId())) {
                throw new BusinessException("目标区域不属于目标门店，请重新选择");
            }

            // 卡座当前位置切到目标门店和区域；条件更新保证卡座仍归属本批次
            int changed = boothMapper.update(null, new LambdaUpdateWrapper<Booth>()
                    .eq(Booth::getId, booth.getId())
                    .eq(Booth::getActiveBatchId, batch.getId())
                    .set(Booth::getCurrentStoreId, batch.getToStoreId())
                    .set(Booth::getCurrentAreaId, area.getId())
                    .set(Booth::getActiveBatchId, null));
            if (changed == 0) {
                throw BusinessException.conflict("卡座占用状态已变化，提交失败，请刷新后重试");
            }

            item.setToAreaId(area.getId());
            finalStoreId = batch.getToStoreId();
            finalAreaId = area.getId();

            // 接收才生成单件去向记录（拒收卡座留在原门店，不产生调配流水）
            TransferRecord record = new TransferRecord();
            record.setBoothNo(item.getBoothNo());
            record.setFromStoreId(item.getFromStoreId());
            record.setFromAreaId(item.getFromAreaId());
            record.setToStoreId(batch.getToStoreId());
            record.setToAreaId(area.getId());
            record.setTransferDate(LocalDate.now());
            record.setRemark("交接批次 " + batch.getBatchNo() + " 接收");
            record.setOperator(operator);
            record.setHandoverBatchId(batch.getId());
            record.setHandoverItemId(item.getId());
            transferRecordMapper.insert(record);
        } else {
            String reason = request.getRejectReason() == null ? "" : request.getRejectReason().trim();
            if (reason.isEmpty()) {
                throw new BusinessException("拒收时必须填写原因");
            }
            if (reason.length() > 500) {
                throw new BusinessException("拒收原因不能超过500字");
            }

            // 拒收：卡座继续保留在原门店，仅释放批次占用
            int changed = boothMapper.update(null, new LambdaUpdateWrapper<Booth>()
                    .eq(Booth::getId, booth.getId())
                    .eq(Booth::getActiveBatchId, batch.getId())
                    .set(Booth::getActiveBatchId, null));
            if (changed == 0) {
                throw BusinessException.conflict("卡座占用状态已变化，提交失败，请刷新后重试");
            }

            item.setRejectReason(reason);
            finalStoreId = item.getFromStoreId();
            finalAreaId = item.getFromAreaId();
        }

        item.setResult(request.getResult());
        item.setVerifiedBy(operator);
        item.setVerifiedAt(now);
        item.setFinalStoreId(finalStoreId);
        item.setFinalAreaId(finalAreaId);
        itemMapper.updateById(item);

        // 更新批次计数；每一件都有明确结果后收口，结果由计数原子推导，避免生成两份最终记录
        int processed = batch.getProcessedCount() + 1;
        int acceptedCount = batch.getAcceptedCount() + (accepted ? 1 : 0);
        int rejectedCount = batch.getRejectedCount() + (rejected ? 1 : 0);

        batch.setProcessedCount(processed);
        batch.setAcceptedCount(acceptedCount);
        batch.setRejectedCount(rejectedCount);
        if (processed >= batch.getTotalCount()) {
            String closeResult;
            if (acceptedCount == batch.getTotalCount()) {
                closeResult = HandoverBatch.RESULT_ALL_ACCEPTED;
            } else if (rejectedCount == batch.getTotalCount()) {
                closeResult = HandoverBatch.RESULT_ALL_REJECTED;
            } else {
                closeResult = HandoverBatch.RESULT_PARTIAL;
            }
            batch.setStatus(HandoverBatch.STATUS_CLOSED);
            batch.setCloseResult(closeResult);
            batch.setClosedBy(operator);
            batch.setClosedAt(now);
        }
        batchMapper.updateById(batch);

        return getBatchDetail(batch.getId());
    }

    @Override
    public List<HandoverBatch> listBatches(Long fromStoreId, Long toStoreId, String status) {
        return batchMapper.selectBatchList(fromStoreId, toStoreId, status);
    }

    @Override
    public HandoverBatch getBatchDetail(Long batchId) {
        HandoverBatch batch = batchMapper.selectDetailById(batchId);
        if (batch == null) {
            throw new BusinessException("批次不存在");
        }
        batch.setItems(itemMapper.selectItemsByBatchId(batchId));
        return batch;
    }

    @Override
    public List<HandoverItem> getItemsByBoothNo(String boothNo) {
        return itemMapper.selectByBoothNo(boothNo);
    }

    // ===== internal helpers =====

    private List<Booth> lockBoothsByItems(List<HandoverItem> items) {
        List<Long> boothIds = items.stream().map(HandoverItem::getBoothId).sorted().collect(Collectors.toList());
        return boothMapper.selectByIdsForUpdate(boothIds);
    }

    private void releaseBooths(List<Booth> booths, Long batchId) {
        // updateById 默认忽略 null 字段，这里用显式 SET 释放占用，并以批次ID为条件防误释放
        for (Booth booth : booths) {
            int changed = boothMapper.update(null, new LambdaUpdateWrapper<Booth>()
                    .eq(Booth::getId, booth.getId())
                    .eq(Booth::getActiveBatchId, batchId)
                    .set(Booth::getActiveBatchId, null));
            if (changed == 0) {
                throw BusinessException.conflict("卡座 " + booth.getBoothNo() + " 占用状态已变化，撤回失败，请刷新");
            }
        }
    }

    private String generateBatchNo() {
        return "HB" + LocalDateTime.now().format(BATCH_NO_FMT)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }

    private String normalizeOperator(String operator) {
        if (operator == null || operator.trim().isEmpty()) {
            return "admin";
        }
        return operator.trim();
    }

    private String resultText(String result) {
        return HandoverItem.RESULT_REJECTED.equals(result) ? "拒收" : "接收";
    }
}
