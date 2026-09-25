package com.example.booth.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 交接批次能力的轻量结构迁移：
 * 仅在列/表缺失时执行，历史数据不删除、不补写、不需要清库。
 */
@Slf4j
@Component
@Order(0)
@RequiredArgsConstructor
public class SchemaMigrationRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        addColumnIfMissing("booth", "status",
            "ALTER TABLE booth ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'IN_USE' COMMENT '卡座状态：IN_USE在用/UNDER_REPAIR维修中/DEACTIVATED已停用' AFTER image_url");
        addColumnIfMissing("booth", "active_batch_id",
            "ALTER TABLE booth ADD COLUMN active_batch_id BIGINT DEFAULT NULL COMMENT '当前占用该卡座的未结束交接批次ID' AFTER initial_area_id");
        addIndexIfMissing("booth", "idx_status", "ALTER TABLE booth ADD INDEX idx_status (status)");
        addIndexIfMissing("booth", "idx_active_batch_id", "ALTER TABLE booth ADD INDEX idx_active_batch_id (active_batch_id)");
        // 早期版本误把 active_batch_id 建成唯一索引，但同批多件卡座的批次ID必然相同，需要移除
        dropIndexIfExists("booth", "uk_booth_active_batch");

        addColumnIfMissing("transfer_record", "handover_batch_id",
            "ALTER TABLE transfer_record ADD COLUMN handover_batch_id BIGINT DEFAULT NULL COMMENT '关联交接批次ID，历史单件调配为空' AFTER operator");
        addColumnIfMissing("transfer_record", "handover_item_id",
            "ALTER TABLE transfer_record ADD COLUMN handover_item_id BIGINT DEFAULT NULL COMMENT '关联批次单件ID，历史单件调配为空' AFTER handover_batch_id");
        addIndexIfMissing("transfer_record", "idx_handover_batch_id",
            "ALTER TABLE transfer_record ADD INDEX idx_handover_batch_id (handover_batch_id)");

        createHandoverBatchTableIfMissing();
        createHandoverItemTableIfMissing();
    }

    private void addColumnIfMissing(String table, String column, String ddl) {
        if (!columnExists(table, column)) {
            log.info("[schema-migration] {}.{} 缺失，执行: {}", table, column, ddl);
            jdbcTemplate.execute(ddl);
        }
    }

    private void addIndexIfMissing(String table, String index, String ddl) {
        if (!indexExists(table, index)) {
            log.info("[schema-migration] 索引 {}.{} 缺失，执行新增", table, index);
            jdbcTemplate.execute(ddl);
        }
    }

    private boolean columnExists(String table, String column) {
        List<String> exists = jdbcTemplate.queryForList(
            "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS " +
            "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
            String.class, table, column);
        return !exists.isEmpty();
    }

    private boolean indexExists(String table, String index) {
        List<String> exists = jdbcTemplate.queryForList(
            "SELECT INDEX_NAME FROM INFORMATION_SCHEMA.STATISTICS " +
            "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND INDEX_NAME = ?",
            String.class, table, index);
        return !exists.isEmpty();
    }

    private void dropIndexIfExists(String table, String index) {
        if (indexExists(table, index)) {
            log.info("[schema-migration] 删除错误的唯一索引 {}.{}", table, index);
            jdbcTemplate.execute("ALTER TABLE " + table + " DROP INDEX " + index);
        }
    }

    private void createHandoverBatchTableIfMissing() {
        jdbcTemplate.execute(
            "CREATE TABLE IF NOT EXISTS handover_batch (" +
            "  id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键'," +
            "  batch_no VARCHAR(40) UNIQUE NOT NULL COMMENT '批次编号'," +
            "  from_store_id BIGINT NOT NULL COMMENT '来源门店ID（整批一致）'," +
            "  to_store_id BIGINT NOT NULL COMMENT '目标门店ID，发出后不可修改'," +
            "  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待发出/IN_TRANSIT待接收/CLOSED已收口/WITHDRAWN已撤回'," +
            "  close_result VARCHAR(20) DEFAULT NULL COMMENT '收口结果：ALL_ACCEPTED全部接收/ALL_REJECTED全部拒收/PARTIAL部分完成'," +
            "  total_count INT NOT NULL DEFAULT 0 COMMENT '总件数'," +
            "  processed_count INT NOT NULL DEFAULT 0 COMMENT '已处理件数'," +
            "  accepted_count INT NOT NULL DEFAULT 0 COMMENT '已接收件数'," +
            "  rejected_count INT NOT NULL DEFAULT 0 COMMENT '已拒收件数'," +
            "  remark VARCHAR(500) COMMENT '备注'," +
            "  initiated_by VARCHAR(50) NOT NULL COMMENT '发起人'," +
            "  issued_by VARCHAR(50) COMMENT '发出操作人'," +
            "  closed_by VARCHAR(50) COMMENT '收口操作人'," +
            "  withdrawn_by VARCHAR(50) COMMENT '撤回操作人'," +
            "  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号'," +
            "  initiated_at DATETIME NOT NULL COMMENT '发起（创建）时间'," +
            "  issued_at DATETIME COMMENT '发出时间'," +
            "  closed_at DATETIME COMMENT '收口时间'," +
            "  withdrawn_at DATETIME COMMENT '撤回时间'," +
            "  created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'," +
            "  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'," +
            "  INDEX idx_from_store_id (from_store_id)," +
            "  INDEX idx_to_store_id (to_store_id)," +
            "  INDEX idx_status (status)," +
            "  INDEX idx_batch_no (batch_no)" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='跨门店卡座交接批次表'");
    }

    private void createHandoverItemTableIfMissing() {
        jdbcTemplate.execute(
            "CREATE TABLE IF NOT EXISTS handover_item (" +
            "  id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键'," +
            "  batch_id BIGINT NOT NULL COMMENT '所属批次ID'," +
            "  booth_id BIGINT NOT NULL COMMENT '卡座ID'," +
            "  booth_no VARCHAR(50) NOT NULL COMMENT '卡座编号'," +
            "  from_store_id BIGINT NOT NULL COMMENT '来源门店ID（发起时快照）'," +
            "  from_area_id BIGINT COMMENT '来源区域ID（发起时快照）'," +
            "  booth_status_snapshot VARCHAR(20) NOT NULL COMMENT '发起时卡座状态快照'," +
            "  result VARCHAR(20) DEFAULT NULL COMMENT '核验结果：ACCEPTED接收/REJECTED拒收，NULL待处理'," +
            "  to_area_id BIGINT COMMENT '接收时选择的目标区域'," +
            "  reject_reason VARCHAR(500) COMMENT '拒收原因'," +
            "  verified_by VARCHAR(50) COMMENT '核验操作人'," +
            "  verified_at DATETIME COMMENT '核验时间'," +
            "  final_store_id BIGINT COMMENT '最终去向门店'," +
            "  final_area_id BIGINT COMMENT '最终去向区域'," +
            "  item_version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号（未处理恒为0）'," +
            "  created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'," +
            "  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'," +
            "  UNIQUE KEY uk_batch_booth (batch_id, booth_id)," +
            "  INDEX idx_batch_id (batch_id)," +
            "  INDEX idx_booth_no (booth_no)," +
            "  INDEX idx_result (result)" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交接批次单件明细表'");
    }
}
