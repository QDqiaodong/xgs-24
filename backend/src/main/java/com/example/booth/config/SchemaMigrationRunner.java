package com.example.booth.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.util.List;
import java.util.Map;

/**
 * 交接批次能力的幂等数据库迁移。
 * 对历史库仅做增量升级（新增列、新增表），不删除、不改动任何历史数据，无需清库或手工补数据。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SchemaMigrationRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        addColumnIfMissing("booth", "status",
            "ALTER TABLE booth ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'IN_USE' COMMENT '状态：IN_USE在用/MAINTENANCE维修中/DISABLED停用' AFTER image_url");
        addColumnIfMissing("transfer_record", "handover_batch_id",
            "ALTER TABLE transfer_record ADD COLUMN handover_batch_id BIGINT DEFAULT NULL COMMENT '交接批次ID（历史单件调配为空）' AFTER operator");

        createTableIfMissing("handover_batch");
        createTableIfMissing("handover_batch_item");
        createTableIfMissing("booth_handover_lock");

        addIndexIfMissing("transfer_record", "idx_handover_batch_id",
            "ALTER TABLE transfer_record ADD INDEX idx_handover_batch_id (handover_batch_id)");
    }

    private void addColumnIfMissing(String table, String column, String ddl) {
        if (columnExists(table, column)) {
            return;
        }
        log.info("Schema migration: adding column {}.{}", table, column);
        jdbcTemplate.execute(ddl);
    }

    private void addIndexIfMissing(String table, String index, String ddl) {
        Integer cnt = jdbcTemplate.queryForObject(
            "SELECT COUNT(1) FROM information_schema.statistics " +
                "WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?",
            Integer.class, table, index);
        if (cnt != null && cnt > 0) {
            return;
        }
        log.info("Schema migration: adding index {} on {}", index, table);
        jdbcTemplate.execute(ddl);
    }

    private boolean columnExists(String table, String column) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "SELECT 1 FROM information_schema.columns " +
                "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?",
            table, column);
        return !rows.isEmpty();
    }

    /**
     * 新表的建表语句统一维护在 handover_tables.sql（与 init.sql 引用同一份），缺表时执行该脚本。
     */
    private void createTableIfMissing(String table) {
        Integer cnt = jdbcTemplate.queryForObject(
            "SELECT COUNT(1) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?",
            Integer.class, table);
        if (cnt != null && cnt > 0) {
            return;
        }
        log.info("Schema migration: creating table {}", table);
        try (Connection connection = jdbcTemplate.getDataSource().getConnection()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("sql/handover_tables.sql"));
        } catch (Exception e) {
            throw new IllegalStateException("执行 handover_tables.sql 创建新表失败: " + table, e);
        }
    }
}
