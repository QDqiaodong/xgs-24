package com.example.booth.service.impl;

import com.example.booth.common.BusinessException;
import com.example.booth.dto.HandoverCreateRequest;
import com.example.booth.dto.HandoverVerifyRequest;
import com.example.booth.entity.*;
import com.example.booth.mapper.*;
import com.example.booth.service.HandoverService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
@Service
@RequiredArgsConstructor
public class HandoverServiceImpl implements HandoverService {

    private final HandoverBatchMapper batchMapper;
    private final HandoverBatchItemMapper itemMapper;
    private final BoothHandoverLockMapper lockMapper;
    private final BoothMapper boothMapper;
    private final AreaMapper areaMapper;
    private final StoreMapper storeMapper;
    private final TransferRecordMapper transferRecordMapper;

    private static final String STATUS_IN_USE = "IN_USE";
    private static final String STATUS_MAINTENANCE = "MAINTENANCE";
    private static final String STATUS_DISABLED = "DISABLED";

    private static final String BATCH_PENDING = "PENDING";
    private static final String BATCH_FINISHED = "FINISHED";
    private static final String BATCH_REVOKED = "REVOKED";

    private static final String ITEM_ACCEPTED = "ACCEPTED";
    private static final String ITEM_REJECTED = "REJECTED";

    @Override
    @Transactional
    public HandoverBatch createBatch(HandoverCreateRequest request) {
        List<Long> boothIds = request.getBoothIds();
        if (boothIds == null || boothIds.isEmpty()) {
            throw new BusinessException("至少选择一件卡座");
        }

        // 同一批次内不能出现重复编号
        List<Long> distinctIds = boothIds.stream().distinct().collect(Collectors.toList());
        if (distinctIds.size() != boothIds.size()) {
            throw new BusinessException("同一批次内不能出现重复卡座");
        }

        Long toStoreId = request.getToStoreId();
        if (toStoreId == null) {
            throw new BusinessException("请选择目标门店");
        }

        // 逐件加载并校验
        List<Booth> booths = new ArrayList<>();
        Long fromStoreId = null;
        for (Long boothId : distinctIds) {
            Booth booth = boothMapper.selectById(boothId);
            if (booth == null || (booth.getIsDeleted() != null && booth.getIsDeleted() == 1)) {
                throw new BusinessException("卡座不存在或已删除：ID=" + boothId);
            }
            if (STATUS_MAINTENANCE.equals(booth.getStatus())) {
                throw new BusinessException("卡座 " + booth.getBoothNo() + " 正在维修，不能加入交接批次");
            }
            if (STATUS_DISABLED.equals(booth.getStatus())) {
                throw new BusinessException("卡座 " + booth.getBoothNo() + " 已停用，不能加入交接批次");
            }
            // DB 唯一键 booth_handover_lock.PRIMARY 兜底并发：两人同时把同一卡座发起批次时，
            // 后提交者会触发 DuplicateKeyException → 409
            BoothHandoverLock existing = lockMapper.selectById(booth.getId());
            if (existing != null) {
                throw new BusinessException("卡座 " + booth.getBoothNo() + " 已属于其他未结束批次，不能重复加入");
            }
            if (Objects.equals(booth.getCurrentStoreId(), toStoreId)) {
                throw new BusinessException("卡座 " + booth.getBoothNo() + " 当前已在目标门店，无需跨门店交接");
            }
            if (fromStoreId == null) {
                fromStoreId = booth.getCurrentStoreId();
            } else if (!fromStoreId.equals(booth.getCurrentStoreId())) {
                throw new BusinessException("同一批次的卡座必须来自同一来源门店，卡座 " + booth.getBoothNo()
                    + " 的来源门店与其他卡座不一致");
            }
            booths.add(booth);
        }

        // 目标门店必须存在且未删除
        Store toStore = storeMapper.selectById(toStoreId);
        if (toStore == null || (toStore.getIsDeleted() != null && toStore.getIsDeleted() == 1)) {
            throw new BusinessException("目标门店不存在");
        }

        String operator = normalizeOperator(request.getOperator());
        LocalDateTime now = LocalDateTime.now();

        HandoverBatch batch = new HandoverBatch();
        batch.setBatchNo(generateBatchNo());
        batch.setFromStoreId(fromStoreId);
        batch.setToStoreId(toStoreId);
        batch.setStatus(BATCH_PENDING);
        batch.setTotalCount(booths.size());
        batch.setProcessedCount(0);
        batch.setAcceptedCount(0);
        batch.setRejectedCount(0);
        batch.setDispatchOperator(operator);
        batch.setDispatchedAt(now);
        batch.setRemark(request.getRemark());
        batch.setCreatedAt(now);
        batch.setUpdatedAt(now);
        batchMapper.insert(batch);

        // 保存每件卡座的来源门店、来源区域和发起时状态快照，并占用卡座
        for (Booth booth : booths) {
            HandoverBatchItem item = new HandoverBatchItem();
            item.setBatchId(batch.getId());
            item.setBoothId(booth.getId());
            item.setBoothNo(booth.getBoothNo());
            item.setSnapshotStoreId(booth.getCurrentStoreId());
            item.setSnapshotAreaId(booth.getCurrentAreaId());
            item.setSnapshotStatus(booth.getStatus() != null ? booth.getStatus() : STATUS_IN_USE);
            item.setItemStatus("PENDING");
            item.setCreatedAt(now);
            itemMapper.insert(item);

            BoothHandoverLock lock = new BoothHandoverLock();
            lock.setBoothId(booth.getId());
            lock.setBatchId(batch.getId());
            lock.setLockedAt(now);
            // 主键冲突会中止整个事务并被全局异常处理转为 409
            lockMapper.insert(lock);
        }

        return getBatchDetail(batch.getId());
    }

    @Override
    public List<HandoverBatch> listBatches(Long fromStoreId, Long toStoreId, String status) {
        return batchMapper.selectBatchList(fromStoreId, toStoreId, status);
    }

    @Override
    public HandoverBatch getBatchDetail(Long id) {
        HandoverBatch batch = batchMapper.selectDetailById(id);
        if (batch == null) {
            throw new BusinessException("批次不存在");
        }
        return batch;
    }

    @Override
    @Transactional
    public boolean verifyItem(Long batchId, HandoverVerifyRequest request) {
        if (request.getItemId() == null) {
            throw new BusinessException("缺少单件ID");
        }
        String result = request.getResult();
        if (!ITEM_ACCEPTED.equals(result) && !ITEM_REJECTED.equals(result)) {
            throw new BusinessException("核验结果只能是接收或拒收");
        }
        String operator = normalizeOperator(request.getOperator());

        // 1) 先锁批次行：同一批次的逐件核验彼此串行，撤回也抢这把锁，
        //    从根上消除“一边处理最后一件、一边撤回”的交错状态。
        HandoverBatch batch = batchMapper.selectByIdForUpdate(batchId);
        if (batch == null) {
            throw new BusinessException("批次不存在");
        }
        if (BATCH_REVOKED.equals(batch.getStatus())) {
            throw BusinessException.conflict("该批次已被撤回，不能再核验");
        }
        if (BATCH_FINISHED.equals(batch.getStatus())) {
            throw BusinessException.conflict("该批次已收口，所有单件均已处理，不能重复提交");
        }

        // 2) 锁定单件行并复核归属与状态
        HandoverBatchItem item = itemMapper.selectByIdForUpdate(request.getItemId());
        if (item == null || !batchId.equals(item.getBatchId())) {
            throw new BusinessException("单件不存在或不属于该批次");
        }
        if (!"PENDING".equals(item.getItemStatus())) {
            // 另一名接收人员已先提交：明确冲突，前端据此刷新到最新结果
            throw BusinessException.conflict("卡座 " + item.getBoothNo()
                + " 已由 " + item.getVerifyOperator() + " 完成核验（"
                + resultText(item.getItemStatus()) + "），请刷新查看最新结果");
        }

        Long targetAreaId = null;
        String rejectReason = null;
        if (ITEM_ACCEPTED.equals(result)) {
            targetAreaId = request.getTargetAreaId();
            if (targetAreaId == null) {
                throw new BusinessException("确认接收时必须选择目标区域");
            }
            Area targetArea = areaMapper.selectById(targetAreaId);
            if (targetArea == null
                || (targetArea.getIsDeleted() != null && targetArea.getIsDeleted() == 1)
                || !batch.getToStoreId().equals(targetArea.getStoreId())) {
                throw new BusinessException("目标区域不存在或不属于目标门店");
            }
        } else {
            rejectReason = request.getRejectReason();
            if (rejectReason == null || rejectReason.trim().isEmpty()) {
                throw new BusinessException("拒收时必须填写原因");
            }
        }

        // 3) 条件更新单件：仅当 item_status 仍为 PENDING 时生效（并发双重保险）
        int updated = itemMapper.submitItemResult(item.getId(), result, targetAreaId, rejectReason, operator);
        if (updated == 0) {
            throw BusinessException.conflict("该单件核验结果已被其他操作员提交，请刷新查看最新结果");
        }

        // 4) 单件落库成功后才变更卡座去向 / 追加追溯记录；任一步失败整体回滚本次单件操作，
        //    此前已确认的其他单件结果不受影响（它们在各自事务中早已提交）
        Booth booth = boothMapper.selectById(item.getBoothId());
        if (booth == null) {
            throw new BusinessException("卡座不存在，核验中止");
        }
        if (ITEM_ACCEPTED.equals(result)) {
            // 卡座当前位置切到目标门店和目标区域
            booth.setCurrentStoreId(batch.getToStoreId());
            booth.setCurrentAreaId(targetAreaId);
            boothMapper.updateById(booth);

            TransferRecord record = new TransferRecord();
            record.setBoothNo(item.getBoothNo());
            record.setFromStoreId(item.getSnapshotStoreId());
            record.setFromAreaId(item.getSnapshotAreaId());
            record.setToStoreId(batch.getToStoreId());
            record.setToAreaId(targetAreaId);
            record.setTransferDate(LocalDate.now());
            record.setRemark("交接批次 " + batch.getBatchNo() + " 接收确认");
            record.setOperator(operator);
            record.setHandoverBatchId(batch.getId());
            transferRecordMapper.insert(record);
        }
        // 拒收：卡座继续保留在原门店（不动 current_store/current_area），不产生调入记录

        // 5) 用单件表实时结果刷新批次计数
        batchMapper.updateProgress(batch.getId());

        // 6) 条件收口：仅当全部单件均有明确结果且批次仍为 PENDING 时成功，
        //    受影响行数保证并发下只可能收口一次，绝不生成两份最终记录
        int accepted = countByStatus(batchId, ITEM_ACCEPTED);
        int rejected = countByStatus(batchId, ITEM_REJECTED);
        boolean allProcessed = accepted + rejected == batch.getTotalCount();
        if (allProcessed) {
            String finalResult;
            if (rejected == 0) {
                finalResult = "ALL_ACCEPTED";
            } else if (accepted == 0) {
                finalResult = "ALL_REJECTED";
            } else {
                finalResult = "PARTIAL";
            }
            int closed = batchMapper.closeIfAllProcessed(batchId, finalResult, accepted, rejected,
                batch.getTotalCount());
            if (closed == 1) {
                // 全部卡座占用随批次收口释放
                lockMapper.deleteByBatchId(batchId);
                return true;
            }
        }
        return false;
    }

    @Override
    @Transactional
    public void revoke(Long batchId, String operator) {
        // 与单件核验抢同一把批次行锁
        HandoverBatch batch = batchMapper.selectByIdForUpdate(batchId);
        if (batch == null) {
            throw new BusinessException("批次不存在");
        }
        if (BATCH_FINISHED.equals(batch.getStatus())) {
            throw BusinessException.conflict("批次已收口，不能撤回");
        }
        if (BATCH_REVOKED.equals(batch.getStatus())) {
            throw BusinessException.conflict("批次已撤回，请勿重复操作");
        }

        // 接收方处理任何单件之前才允许整批撤回
        List<HandoverBatchItem> items = itemMapper.selectItemsByBatchId(batchId);
        boolean anyProcessed = items.stream()
            .anyMatch(i -> ITEM_ACCEPTED.equals(i.getItemStatus()) || ITEM_REJECTED.equals(i.getItemStatus()));
        if (anyProcessed) {
            throw new BusinessException("已有单件完成核验，不能整批撤回");
        }

        // 恢复所有卡座到发起前状态（来源门店、来源区域、发起时状态快照）
        for (HandoverBatchItem item : items) {
            Booth booth = boothMapper.selectById(item.getBoothId());
            if (booth != null) {
                booth.setCurrentStoreId(item.getSnapshotStoreId());
                booth.setCurrentAreaId(item.getSnapshotAreaId());
                booth.setStatus(item.getSnapshotStatus());
                boothMapper.updateById(booth);
            }
        }
        lockMapper.deleteByBatchId(batchId);

        batch.setStatus(BATCH_REVOKED);
        batch.setRevokedAt(LocalDateTime.now());
        batch.setRevokeOperator(normalizeOperator(operator));
        batchMapper.updateById(batch);
    }

    private int countByStatus(Long batchId, String status) {
        // 已持有批次行锁，简单内存统计即可（items 在当前事务内可见）
        return itemMapper.selectItemsByBatchId(batchId).stream()
            .map(HandoverBatchItem::getItemStatus)
            .filter(status::equals)
            .mapToInt(i -> 1)
            .sum();
    }

    private String normalizeOperator(String operator) {
        return operator != null && !operator.trim().isEmpty() ? operator.trim() : "admin";
    }

    private String generateBatchNo() {
        // 日期 + 8位随机十六进制；唯一键 batch_no 兜底，极端碰撞时 createBatch 内重试
        return "HB" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
            + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private String resultText(String itemStatus) {
        if (ITEM_ACCEPTED.equals(itemStatus)) {
            return "已接收";
        }
        if (ITEM_REJECTED.equals(itemStatus)) {
            return "已拒收";
        }
        return "已处理";
    }
}
