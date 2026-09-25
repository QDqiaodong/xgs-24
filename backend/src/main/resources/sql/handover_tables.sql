-- 交接批次相关新表（幂等）。init.sql 与应用启动迁移共用本文件，保持唯一定义。
SET NAMES utf8mb4;

-- 交接批次表
CREATE TABLE IF NOT EXISTS handover_batch (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    batch_no VARCHAR(40) UNIQUE NOT NULL COMMENT '批次编号',
    from_store_id BIGINT NOT NULL COMMENT '来源（调出）门店ID',
    to_store_id BIGINT NOT NULL COMMENT '目标（接收）门店ID',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待接收/FINISHED已完成/REVOKED已撤回',
    total_count INT NOT NULL DEFAULT 0 COMMENT '总件数',
    processed_count INT NOT NULL DEFAULT 0 COMMENT '已处理件数',
    accepted_count INT NOT NULL DEFAULT 0 COMMENT '已接收件数',
    rejected_count INT NOT NULL DEFAULT 0 COMMENT '已拒收件数',
    result VARCHAR(20) DEFAULT NULL COMMENT '收口结果：ALL_ACCEPTED全部接收/ALL_REJECTED全部拒收/PARTIAL部分完成',
    dispatch_operator VARCHAR(50) COMMENT '发起人',
    dispatched_at DATETIME COMMENT '发起（发出）时间',
    closed_at DATETIME COMMENT '收口时间',
    revoked_at DATETIME COMMENT '撤回时间',
    revoke_operator VARCHAR(50) COMMENT '撤回操作人',
    remark VARCHAR(500) COMMENT '备注',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_from_store_id (from_store_id),
    INDEX idx_to_store_id (to_store_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交接批次表';

-- 交接批次单件表
CREATE TABLE IF NOT EXISTS handover_batch_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    batch_id BIGINT NOT NULL COMMENT '批次ID',
    booth_id BIGINT NOT NULL COMMENT '卡座ID',
    booth_no VARCHAR(50) NOT NULL COMMENT '卡座编号',
    snapshot_store_id BIGINT NOT NULL COMMENT '发起时来源门店快照ID',
    snapshot_area_id BIGINT COMMENT '发起时来源区域快照ID',
    snapshot_status VARCHAR(20) NOT NULL COMMENT '发起时卡座状态快照',
    item_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待核验/ACCEPTED已接收/REJECTED已拒收',
    target_area_id BIGINT COMMENT '核验接收时选择的目标区域ID',
    reject_reason VARCHAR(500) COMMENT '拒收原因',
    verify_operator VARCHAR(50) COMMENT '核验操作人',
    verified_at DATETIME COMMENT '核验时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_batch_booth (batch_id, booth_id),
    UNIQUE KEY uk_batch_booth_no (batch_id, booth_no),
    INDEX idx_batch_id (batch_id),
    INDEX idx_booth_no (booth_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交接批次单件表';

-- 卡座交接占用表：同一卡座同一时间只能属于一个未结束批次（DB级唯一约束）
CREATE TABLE IF NOT EXISTS booth_handover_lock (
    booth_id BIGINT NOT NULL COMMENT '卡座ID',
    batch_id BIGINT NOT NULL COMMENT '占用中的批次ID',
    locked_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '占用时间',
    PRIMARY KEY (booth_id),
    INDEX idx_batch_id (batch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卡座交接占用表';
