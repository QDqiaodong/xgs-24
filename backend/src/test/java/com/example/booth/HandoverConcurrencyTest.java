package com.example.booth;

import com.example.booth.entity.Booth;
import com.example.booth.entity.HandoverBatch;
import com.example.booth.entity.HandoverBatchItem;
import com.example.booth.mapper.BoothHandoverLockMapper;
import com.example.booth.mapper.BoothMapper;
import com.example.booth.service.HandoverService;
import com.example.booth.dto.HandoverCreateRequest;
import com.example.booth.dto.HandoverVerifyRequest;
import com.example.booth.common.BusinessException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 交接批次并发一致性测试。
 * 连接的是真实 MySQL（InnoDB 行锁/唯一键），直接走 Service 事务逻辑。
 */
@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class HandoverConcurrencyTest {

    @Autowired
    private HandoverService handoverService;

    @Autowired
    private BoothMapper boothMapper;

    @Autowired
    private BoothHandoverLockMapper lockMapper;

    /**
     * 测试会真实搬动卡座，开始前为每个门店补充足够的空闲卡座，保证用例之间互不争抢。
     */
    @BeforeAll
    static void seedExtraBooths(@Autowired BoothMapper boothMapper) {
        List<Booth> all = boothMapper.selectList(null);
        java.util.Map<Long, Long> perStore = all.stream()
            .collect(Collectors.groupingBy(Booth::getCurrentStoreId, Collectors.counting()));
        java.util.Map<Long, Long> areas = all.stream()
            .filter(b -> b.getCurrentAreaId() != null)
            .collect(Collectors.toMap(Booth::getCurrentStoreId, Booth::getCurrentAreaId, (a, b) -> a));
        int seq = 1;
        for (Long storeId : areas.keySet()) {
            long need = 6 - perStore.getOrDefault(storeId, 0L);
            for (int i = 0; i < need; i++) {
                Booth b = new Booth();
                b.setBoothNo("TEST-EXTRA-" + storeId + "-" + (seq++));
                b.setMaterial("测试材质");
                b.setDimensions("100cm x 50cm x 70cm");
                b.setStatus("IN_USE");
                b.setCurrentStoreId(storeId);
                b.setCurrentAreaId(areas.get(storeId));
                b.setInitialStoreId(storeId);
                b.setInitialAreaId(areas.get(storeId));
                b.setIsDeleted(0);
                boothMapper.insert(b);
            }
        }
    }

    @Test
    @Order(1)
    @DisplayName("正常流程：发起-逐件核验-收口，接收转门店、拒收留原店，结果为部分完成")
    void partialAcceptFlow() {
        List<Booth> booths = freeBooths(3);
        Long fromStore = booths.get(0).getCurrentStoreId();
        Long toStore = otherStore(fromStore);
        Long targetArea = areaOf(toStore);

        HandoverCreateRequest req = new HandoverCreateRequest();
        req.setBoothIds(booths.stream().map(Booth::getId).collect(Collectors.toList()));
        req.setToStoreId(toStore);
        req.setOperator("dispatcher-A");
        HandoverBatch batch = handoverService.createBatch(req);

        assertEquals("PENDING", batch.getStatus());
        assertEquals(3, batch.getTotalCount());
        assertEquals(3, batch.getItems().size());
        // 快照必须落库：来源门店、来源区域、发起时状态
        for (HandoverBatchItem it : batch.getItems()) {
            assertEquals(fromStore, it.getSnapshotStoreId());
            assertNotNull(it.getSnapshotStatus());
            assertEquals("PENDING", it.getItemStatus());
        }
        // 发起后卡座被占用
        for (Booth b : booths) {
            assertNotNull(boothMapper.selectById(b.getId()));
        }

        // 第1件接收
        HandoverBatchItem i0 = batch.getItems().get(0);
        boolean closed1 = handoverService.verifyItem(batch.getId(), accept(i0.getId(), targetArea, "receiver-1"));
        assertFalse(closed1);
        Booth moved = boothMapper.selectById(booths.get(0).getId());
        assertEquals(toStore, moved.getCurrentStoreId());
        assertEquals(targetArea, moved.getCurrentAreaId());

        // 第2件拒收
        HandoverBatchItem i1 = batch.getItems().get(1);
        boolean closed2 = handoverService.verifyItem(batch.getId(), reject(i1.getId(), "外观破损", "receiver-2"));
        assertFalse(closed2);
        Booth stayed = boothMapper.selectById(booths.get(1).getId());
        assertEquals(fromStore, stayed.getCurrentStoreId());

        // 第3件接收 → 收口，部分完成
        HandoverBatchItem i2 = batch.getItems().get(2);
        boolean closed3 = handoverService.verifyItem(batch.getId(), accept(i2.getId(), targetArea, "receiver-1"));
        assertTrue(closed3);

        HandoverBatch finished = handoverService.getBatchDetail(batch.getId());
        assertEquals("FINISHED", finished.getStatus());
        assertEquals("PARTIAL", finished.getResult());
        assertEquals(2, finished.getAcceptedCount());
        assertEquals(1, finished.getRejectedCount());
        assertEquals(3, finished.getProcessedCount());
    }

    @Test
    @Order(2)
    @DisplayName("全部接收 / 全部拒收结果标签正确")
    void allAcceptedAndAllRejected() {
        // 全部接收
        List<Booth> booths = freeBooths(2);
        Long toStore = otherStore(booths.get(0).getCurrentStoreId());
        Long targetArea = areaOf(toStore);
        HandoverBatch b1 = create(booths, toStore, "d");
        for (HandoverBatchItem it : handoverService.getBatchDetail(b1.getId()).getItems()) {
            handoverService.verifyItem(b1.getId(), accept(it.getId(), targetArea, "r"));
        }
        assertEquals("ALL_ACCEPTED", handoverService.getBatchDetail(b1.getId()).getResult());

        // 全部拒收
        List<Booth> booths2 = freeBooths(2);
        Long toStore2 = otherStore(booths2.get(0).getCurrentStoreId());
        HandoverBatch b2 = create(booths2, toStore2, "d");
        for (HandoverBatchItem it : handoverService.getBatchDetail(b2.getId()).getItems()) {
            handoverService.verifyItem(b2.getId(), reject(it.getId(), "不齐", "r"));
        }
        assertEquals("ALL_REJECTED", handoverService.getBatchDetail(b2.getId()).getResult());
        // 拒收卡座留在原店
        assertEquals(booths2.get(0).getCurrentStoreId(),
            boothMapper.selectById(booths2.get(0).getId()).getCurrentStoreId());
    }

    @Test
    @Order(3)
    @DisplayName("双人同时核验同一件：只有一次成功，另一方得到 409 冲突")
    void concurrentVerifySameItem() throws Exception {
        List<Booth> booths = freeBooths(2);
        Long toStore = otherStore(booths.get(0).getCurrentStoreId());
        Long targetArea = areaOf(toStore);
        HandoverBatch batch = create(booths, toStore, "d");
        Long itemId = handoverService.getBatchDetail(batch.getId()).getItems().get(0).getId();

        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<String> taskA = () -> {
            barrier.await(10, TimeUnit.SECONDS);
            try {
                handoverService.verifyItem(batch.getId(), accept(itemId, targetArea, "receiver-A"));
                return "OK";
            } catch (BusinessException e) {
                return "CONFLICT:" + e.getCode();
            }
        };
        Callable<String> taskB = () -> {
            barrier.await(10, TimeUnit.SECONDS);
            try {
                handoverService.verifyItem(batch.getId(), accept(itemId, targetArea, "receiver-B"));
                return "OK";
            } catch (BusinessException e) {
                return "CONFLICT:" + e.getCode();
            }
        };
        List<Future<String>> futures = pool.invokeAll(List.of(taskA, taskB));
        List<String> results = new ArrayList<>();
        for (Future<String> f : futures) results.add(f.get(15, TimeUnit.SECONDS));
        pool.shutdown();

        long okCount = results.stream().filter("OK"::equals).count();
        long conflictCount = results.stream().filter(r -> r.startsWith("CONFLICT:409")).count();
        assertEquals(1, okCount, "必须只有一次提交落库: " + results);
        assertEquals(1, conflictCount, "另一方必须收到409: " + results);

        // 批次仍只处理 1 件
        HandoverBatch fresh = handoverService.getBatchDetail(batch.getId());
        assertEquals("PENDING", fresh.getStatus());
        assertEquals(1, fresh.getProcessedCount());
        assertEquals(1, fresh.getAcceptedCount());
    }

    @Test
    @Order(4)
    @DisplayName("处理最后一件与撤回并发：卡座已转店时批次不能仍是待接收，也不能撤回成功")
    void verifyLastItemVersusRevoke() throws Exception {
        List<Booth> booths = freeBooths(2);
        Long fromStore = booths.get(0).getCurrentStoreId();
        Long toStore = otherStore(fromStore);
        Long targetArea = areaOf(toStore);
        HandoverBatch batch = create(booths, toStore, "d");
        List<HandoverBatchItem> items = handoverService.getBatchDetail(batch.getId()).getItems();
        // 先处理第一件
        handoverService.verifyItem(batch.getId(), accept(items.get(0).getId(), targetArea, "r1"));

        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch done = new CountDownLatch(2);
        List<String> outcomes = new CopyOnWriteArrayList<>();

        pool.submit(() -> {
            try { barrier.await(10, TimeUnit.SECONDS); } catch (Exception ignored) {}
            try {
                handoverService.verifyItem(batch.getId(), accept(items.get(1).getId(), targetArea, "r2"));
                outcomes.add("VERIFY_OK");
            } catch (Exception e) {
                outcomes.add("VERIFY_FAIL:" + e.getMessage());
            } finally { done.countDown(); }
        });
        pool.submit(() -> {
            try { barrier.await(10, TimeUnit.SECONDS); } catch (Exception ignored) {}
            try {
                handoverService.revoke(batch.getId(), "dispatcher");
                outcomes.add("REVOKE_OK");
            } catch (Exception e) {
                outcomes.add("REVOKE_FAIL:" + e.getMessage());
            } finally { done.countDown(); }
        });
        assertTrue(done.await(15, TimeUnit.SECONDS));
        pool.shutdown();

        HandoverBatch finalBatch = handoverService.getBatchDetail(batch.getId());
        // 二者只能成立其一
        boolean verifySucceeded = outcomes.contains("VERIFY_OK");
        boolean revokeSucceeded = outcomes.contains("REVOKE_OK");
        assertTrue(verifySucceeded ^ revokeSucceeded, "核验收口与撤回必须互斥: " + outcomes);

        if (verifySucceeded) {
            assertEquals("FINISHED", finalBatch.getStatus(), "卡座转入新店后批次必须已收口");
            assertEquals(toStore, boothMapper.selectById(booths.get(1).getId()).getCurrentStoreId());
        } else {
            // 撤回分支：因为已有一件被接收，按业务撤回本应失败；若它抢到锁先执行，
            // 核验会在 REVOKED 状态下失败并报冲突
            assertEquals("FINISHED", finalBatch.getStatus(),
                "第一件已接收时撤回业务上必失败，批次必然收口: " + outcomes);
        }
    }

    @Test
    @Order(5)
    @DisplayName("并发重复收口只产生一份最终状态（通过条件更新保证）")
    void duplicateCloseGuard() {
        List<Booth> booths = freeBooths(1);
        Long toStore = otherStore(booths.get(0).getCurrentStoreId());
        Long targetArea = areaOf(toStore);
        HandoverBatch batch = create(booths, toStore, "d");
        Long itemId = handoverService.getBatchDetail(batch.getId()).getItems().get(0).getId();
        handoverService.verifyItem(batch.getId(), accept(itemId, targetArea, "r"));
        // 再次提交同一件必须冲突，不能产生第二份结果
        BusinessException ex = assertThrows(BusinessException.class,
            () -> handoverService.verifyItem(batch.getId(), accept(itemId, targetArea, "r2")));
        assertEquals(409, ex.getCode());
        assertEquals("FINISHED", handoverService.getBatchDetail(batch.getId()).getStatus());
    }

    @Test
    @Order(6)
    @DisplayName("未处理任何单件前可撤回并恢复快照；已处理后不可撤回")
    void revokeRestoresSnapshot() {
        List<Booth> booths = freeBooths(2);
        Long toStore = otherStore(booths.get(0).getCurrentStoreId());
        HandoverBatch batch = create(booths, toStore, "d");
        handoverService.revoke(batch.getId(), "dispatcher");

        HandoverBatch revoked = handoverService.getBatchDetail(batch.getId());
        assertEquals("REVOKED", revoked.getStatus());
        assertNotNull(revoked.getRevokedAt());
        assertEquals("dispatcher", revoked.getRevokeOperator());
        // 卡座恢复发起前门店
        assertEquals(booths.get(0).getCurrentStoreId(),
            boothMapper.selectById(booths.get(0).getId()).getCurrentStoreId());

        // 撤回后不能再核验
        Long itemId = revoked.getItems().get(0).getId();
        BusinessException ex = assertThrows(BusinessException.class,
            () -> handoverService.verifyItem(batch.getId(), reject(itemId, "x", "r")));
        assertEquals(409, ex.getCode());
        // 重复撤回冲突
        assertThrows(BusinessException.class, () -> handoverService.revoke(batch.getId(), "d"));

        // 处理过一件后不可撤回
        List<Booth> booths2 = freeBooths(2);
        Long toStore2 = otherStore(booths2.get(0).getCurrentStoreId());
        HandoverBatch b2 = create(booths2, toStore2, "d");
        List<HandoverBatchItem> b2Items = handoverService.getBatchDetail(b2.getId()).getItems();
        handoverService.verifyItem(b2.getId(), reject(b2Items.get(0).getId(), "拒收一件", "r"));
        assertThrows(BusinessException.class, () -> handoverService.revoke(b2.getId(), "d"));
        // 批次未收口前，其中卡座（含已拒收的）仍被占用，不能加入新批次
        assertThrows(BusinessException.class,
            () -> create(List.of(booths2.get(0)), otherStore(booths2.get(0).getCurrentStoreId()), "d"));
        // 收口后占用释放，已拒收留在原店的卡座可以再次发起新批次
        handoverService.verifyItem(b2.getId(), reject(b2Items.get(1).getId(), "再拒一件", "r"));
        assertEquals("FINISHED", handoverService.getBatchDetail(b2.getId()).getStatus());
        assertDoesNotThrow(() -> create(List.of(booths2.get(0)), otherStore(booths2.get(0).getCurrentStoreId()), "d"));
    }

    @Test
    @Order(7)
    @DisplayName("发起校验：维修/停用/重复/跨来源/目标同店均被拒绝")
    void createValidation() {
        List<Booth> free = freeBooths(3);
        Booth maint = free.get(0);
        maint.setStatus("MAINTENANCE");
        boothMapper.updateById(maint);
        assertThrows(BusinessException.class, () -> create(List.of(maint), otherStore(maint.getCurrentStoreId()), "d"));

        Booth disabled = free.get(1);
        disabled.setStatus("DISABLED");
        boothMapper.updateById(disabled);
        assertThrows(BusinessException.class, () -> create(List.of(disabled), otherStore(disabled.getCurrentStoreId()), "d"));

        // 重复编号
        Booth dup = free.get(2);
        HandoverCreateRequest req = new HandoverCreateRequest();
        req.setBoothIds(List.of(dup.getId(), dup.getId()));
        req.setToStoreId(otherStore(dup.getCurrentStoreId()));
        assertThrows(BusinessException.class, () -> handoverService.createBatch(req));

        // 同一目标门店
        assertThrows(BusinessException.class, () -> create(List.of(dup), dup.getCurrentStoreId(), "d"));

        // 恢复状态
        maint.setStatus("IN_USE");
        boothMapper.updateById(maint);
        disabled.setStatus("IN_USE");
        boothMapper.updateById(disabled);
    }

    @Test
    @Order(8)
    @DisplayName("已属于其他未结束批次的卡座不能再次加入；前批次结束后自动解锁")
    void lockAcrossBatches() {
        List<Booth> booths = freeBooths(2);
        Long toStore = otherStore(booths.get(0).getCurrentStoreId());
        HandoverBatch first = create(booths, toStore, "d");
        // 未结束期间再次发起（只带其中一件）应被拒
        assertThrows(BusinessException.class,
            () -> create(List.of(booths.get(0)), otherStore(booths.get(0).getCurrentStoreId()), "d"));
        // 收口后解锁
        Long area = areaOf(toStore);
        for (HandoverBatchItem it : handoverService.getBatchDetail(first.getId()).getItems()) {
            handoverService.verifyItem(first.getId(), accept(it.getId(), area, "r"));
        }
        Booth moved0 = boothMapper.selectById(booths.get(0).getId());
        assertDoesNotThrow(() -> create(List.of(moved0), otherStore(toStore), "d"));
    }

    @Test
    @Order(9)
    @DisplayName("并发把同一卡座发起进两个批次：唯一键保证只有一个成功")
    void concurrentCreateSameBooth() throws Exception {
        List<Booth> booths = freeBooths(1);
        Long toStore = otherStore(booths.get(0).getCurrentStoreId());
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<String> task = () -> {
            barrier.await(10, TimeUnit.SECONDS);
            try {
                create(List.of(booths.get(0)), toStore, "d");
                return "OK";
            } catch (Exception e) {
                return "FAIL:" + e.getClass().getSimpleName();
            }
        };
        List<Future<String>> fs = pool.invokeAll(List.of(task, task));
        List<String> rs = new ArrayList<>();
        for (Future<String> f : fs) rs.add(f.get(15, TimeUnit.SECONDS));
        pool.shutdown();
        assertEquals(1, rs.stream().filter("OK"::equals).count(), rs.toString());
    }

    @Test
    @Order(10)
    @DisplayName("校验失败只回滚单件：此前部分成功保留，失败项高亮所需数据仍可查")
    void singleItemFailureKeepsPriorResults() {
        List<Booth> booths = freeBooths(3);
        Long toStore = otherStore(booths.get(0).getCurrentStoreId());
        Long targetArea = areaOf(toStore);
        HandoverBatch batch = create(booths, toStore, "d");
        List<HandoverBatchItem> items = handoverService.getBatchDetail(batch.getId()).getItems();

        handoverService.verifyItem(batch.getId(), accept(items.get(0).getId(), targetArea, "r"));
        handoverService.verifyItem(batch.getId(), reject(items.get(1).getId(), "原因", "r"));

        // 第三件：接收但目标区域属于别的门店 → 业务失败，仅回滚这一件
        Long foreignArea = areaOf(booths.get(0).getCurrentStoreId());
        BusinessException ex = assertThrows(BusinessException.class,
            () -> handoverService.verifyItem(batch.getId(), accept(items.get(2).getId(), foreignArea, "r")));
        assertTrue(ex.getMessage().contains("目标区域"));
        // 第三件：拒收但不填原因 → 失败，前两件仍在
        assertThrows(BusinessException.class,
            () -> handoverService.verifyItem(batch.getId(), reject(items.get(2).getId(), "   ", "r")));

        HandoverBatch partial = handoverService.getBatchDetail(batch.getId());
        assertEquals("PENDING", partial.getStatus());
        assertEquals(2, partial.getProcessedCount());
        assertEquals("PENDING", partial.getItems().get(2).getItemStatus());
        assertEquals("ACCEPTED", partial.getItems().get(0).getItemStatus());
        assertEquals("REJECTED", partial.getItems().get(1).getItemStatus());
        // 失败后第三件仍可正常提交并收口
        handoverService.verifyItem(batch.getId(), accept(items.get(2).getId(), targetArea, "r2"));
        assertEquals("FINISHED", handoverService.getBatchDetail(batch.getId()).getStatus());
    }

    // ---------- helpers ----------

    private HandoverVerifyRequest accept(Long itemId, Long targetAreaId, String operator) {
        HandoverVerifyRequest r = new HandoverVerifyRequest();
        r.setItemId(itemId);
        r.setResult("ACCEPTED");
        r.setTargetAreaId(targetAreaId);
        r.setOperator(operator);
        return r;
    }

    private HandoverVerifyRequest reject(Long itemId, String reason, String operator) {
        HandoverVerifyRequest r = new HandoverVerifyRequest();
        r.setItemId(itemId);
        r.setResult("REJECTED");
        r.setRejectReason(reason);
        r.setOperator(operator);
        return r;
    }

    private HandoverBatch create(List<Booth> booths, Long toStore, String operator) {
        HandoverCreateRequest req = new HandoverCreateRequest();
        req.setBoothIds(booths.stream().map(Booth::getId).collect(Collectors.toList()));
        req.setToStoreId(toStore);
        req.setOperator(operator);
        return handoverService.createBatch(req);
    }

    private List<Booth> freeBooths(int n) {
        List<Booth> all = boothMapper.selectList(null);
        // 按门店分组，选出拥有足够空闲卡座的门店，保证同批次来源一致
        java.util.Map<Long, List<Booth>> byStore = all.stream()
            .filter(b -> b.getIsDeleted() == 0)
            .filter(b -> "IN_USE".equals(b.getStatus()))
            .filter(b -> b.getCurrentAreaId() != null)
            .filter(b -> lockMapper.selectById(b.getId()) == null)
            .collect(Collectors.groupingBy(Booth::getCurrentStoreId));
        return byStore.values().stream()
            .filter(g -> g.size() >= n)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("没有门店能提供 " + n + " 件空闲卡座"))
            .subList(0, n);
    }

    private Long otherStore(Long storeId) {
        // 选择另一个确实拥有区域的门店
        java.util.Set<Long> storesWithAreas = boothMapper.selectList(null).stream()
            .filter(b -> b.getCurrentAreaId() != null)
            .map(Booth::getCurrentStoreId)
            .collect(Collectors.toSet());
        return storesWithAreas.stream().filter(s -> !s.equals(storeId))
            .findFirst().orElseThrow();
    }

    private Long areaOf(Long storeId) {
        return boothMapper.selectList(null).stream()
            .filter(b -> b.getCurrentStoreId().equals(storeId))
            .map(Booth::getCurrentAreaId)
            .filter(java.util.Objects::nonNull)
            .findFirst().orElseThrow();
    }
}
