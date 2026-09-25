SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS store (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    store_name VARCHAR(100) NOT NULL COMMENT '门店名称',
    store_code VARCHAR(50) UNIQUE NOT NULL COMMENT '门店编码',
    address VARCHAR(200) COMMENT '地址',
    parent_id BIGINT DEFAULT 0 COMMENT '上级门店ID',
    is_deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_parent_id (parent_id),
    INDEX idx_is_deleted (is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门店表';

CREATE TABLE IF NOT EXISTS area (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    store_id BIGINT NOT NULL COMMENT '门店ID',
    area_name VARCHAR(50) NOT NULL COMMENT '区域名称',
    area_code VARCHAR(30) COMMENT '区域编码',
    is_deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_store_id (store_id),
    INDEX idx_is_deleted (is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='区域表';

CREATE TABLE IF NOT EXISTS booth (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    booth_no VARCHAR(50) UNIQUE NOT NULL COMMENT '卡座编号',
    material VARCHAR(50) COMMENT '材质',
    dimensions VARCHAR(100) COMMENT '尺寸规格',
    image_url VARCHAR(500) COMMENT '实拍图URL',
    status VARCHAR(20) NOT NULL DEFAULT 'IN_USE' COMMENT '状态：IN_USE在用/MAINTENANCE维修中/DISABLED停用',
    current_store_id BIGINT NOT NULL COMMENT '当前门店ID',
    current_area_id BIGINT COMMENT '当前区域ID',
    initial_store_id BIGINT NOT NULL COMMENT '初始门店ID',
    initial_area_id BIGINT COMMENT '初始区域ID',
    is_deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_current_store_id (current_store_id),
    INDEX idx_current_area_id (current_area_id),
    INDEX idx_booth_no (booth_no),
    INDEX idx_is_deleted (is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卡座表';

CREATE TABLE IF NOT EXISTS transfer_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    booth_no VARCHAR(50) NOT NULL COMMENT '卡座编号',
    from_store_id BIGINT NOT NULL COMMENT '调出门店ID',
    from_area_id BIGINT COMMENT '调出区域ID',
    to_store_id BIGINT NOT NULL COMMENT '调入门店ID',
    to_area_id BIGINT COMMENT '调入区域ID',
    transfer_date DATE NOT NULL COMMENT '调配日期',
    remark VARCHAR(500) COMMENT '备注',
    operator VARCHAR(50) COMMENT '操作人',
    handover_batch_id BIGINT DEFAULT NULL COMMENT '交接批次ID（历史单件调配为空）',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_booth_no (booth_no),
    INDEX idx_from_store_id (from_store_id),
    INDEX idx_to_store_id (to_store_id),
    INDEX idx_transfer_date (transfer_date),
    INDEX idx_handover_batch_id (handover_batch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='调配记录表';

-- 交接批次相关新表定义统一维护在 handover_tables.sql（应用启动迁移也复用该文件）
SOURCE /docker-entrypoint-initdb.d/handover_tables.sql;

INSERT INTO store (store_name, store_code, address, parent_id) VALUES 
('北京总部', 'BJ-HQ', '北京市朝阳区建国路88号', 0),
('上海分公司', 'SH-FG', '上海市浦东新区陆家嘴环路100号', 0),
('北京朝阳门店', 'BJ-CYM', '北京市朝阳区朝阳门外大街18号', 1),
('北京西单店', 'BJ-XD', '北京市西城区西单北大街120号', 1),
('上海人民广场店', 'SH-RMGC', '上海市黄浦区人民广场1号', 2),
('上海徐家汇店', 'SH-XJH', '上海市徐汇区漕溪北路88号', 2);

INSERT INTO area (store_id, area_name, area_code) VALUES 
(3, '室内大厅', 'IN-HALL'),
(3, '靠窗区域', 'WIN-AREA'),
(3, 'VIP包厢', 'VIP-ROOM'),
(4, '室内大厅', 'IN-HALL'),
(4, '户外露台', 'OUT-TER'),
(5, '室内大厅', 'IN-HALL'),
(5, '儿童区', 'KID-AREA'),
(6, '室内大厅', 'IN-HALL'),
(6, '商务区', 'BUS-AREA');

INSERT INTO booth (booth_no, material, dimensions, current_store_id, current_area_id, initial_store_id, initial_area_id) VALUES 
('BOOTH-BJ-CYM-001', '实木', '120cm x 60cm x 75cm', 3, 1, 3, 1),
('BOOTH-BJ-CYM-002', '实木', '120cm x 60cm x 75cm', 3, 1, 3, 1),
('BOOTH-BJ-CYM-003', '金属', '100cm x 50cm x 70cm', 3, 2, 3, 2),
('BOOTH-BJ-CYM-004', '金属', '100cm x 50cm x 70cm', 3, 2, 3, 2),
('BOOTH-BJ-XD-001', '皮质', '150cm x 70cm x 80cm', 4, 4, 4, 4),
('BOOTH-BJ-XD-002', '皮质', '150cm x 70cm x 80cm', 4, 4, 4, 4),
('BOOTH-SH-RMGC-001', '实木', '120cm x 60cm x 75cm', 5, 6, 5, 6),
('BOOTH-SH-RMGC-002', '金属', '100cm x 50cm x 70cm', 5, 7, 5, 7),
('BOOTH-SH-XJH-001', '皮质', '150cm x 70cm x 80cm', 6, 8, 6, 8),
('BOOTH-SH-XJH-002', '实木', '120cm x 60cm x 75cm', 6, 9, 6, 9);

INSERT INTO transfer_record (booth_no, from_store_id, from_area_id, to_store_id, to_area_id, transfer_date, remark, operator) VALUES 
('BOOTH-BJ-CYM-001', 3, 1, 4, 4, '2024-06-15', '门店翻新调配', 'admin'),
('BOOTH-BJ-CYM-003', 3, 2, 5, 6, '2024-07-20', '货品调整', 'admin'),
('BOOTH-SH-RMGC-001', 5, 6, 6, 8, '2024-08-10', '跨区域调配', 'admin');
