## 1. Architecture Design

```mermaid
graph TB
    subgraph Frontend
        FE[Vue3 + Vite + Tailwind CSS]
    end
    
    subgraph Backend
        BE[Spring Boot 3.3]
        Controller[Controller Layer]
        Service[Service Layer]
        Repository[Repository Layer]
    end
    
    subgraph Data Layer
        MySQL[(MySQL 8.0)]
        Redis[(Redis)]
    end
    
    subgraph Infrastructure
        Docker[Docker Compose]
    end
    
    FE -->|HTTP| BE
    BE --> Controller
    Controller --> Service
    Service --> Repository
    Repository --> MySQL
    Service -->|Cache| Redis
    Docker -->|Orchestrates| FE
    Docker -->|Orchestrates| BE
    Docker -->|Orchestrates| MySQL
    Docker -->|Orchestrates| Redis
```

## 2. Technology Description

- **Frontend**: Vue3@3.4 + Vite@5.0 + Tailwind CSS@3.4 + TypeScript
- **Backend**: Spring Boot 3.3 + JDK 17 + MyBatis-Plus + MySQL 8.0 + Redis 7.0
- **Containerization**: Docker + Docker Compose
- **Frontend Registry**: 华为云 npm 国内镜像 (https://mirrors.huaweicloud.com/repository/npm/)
- **Backend Registry**: 京东开源 Maven 镜像 (https://maven.jd.com/)

## 3. Route Definitions

| Route | Purpose |
|-------|---------|
| / | 首页仪表盘 |
| /stores | 门店区域管理 |
| /booths | 卡座管理 |
| /booths/:id | 卡座详情 |
| /transfer | 调配登记 |

## 4. API Definitions

### 4.1 门店管理 APIs
| Method | Path | Purpose |
|--------|------|---------|
| GET | /api/stores | 获取门店树形列表 |
| POST | /api/stores | 创建门店 |
| PUT | /api/stores/{id} | 更新门店 |
| DELETE | /api/stores/{id} | 删除门店 |
| POST | /api/stores/{storeId}/areas | 创建区域 |
| PUT | /api/stores/{storeId}/areas/{areaId} | 更新区域 |
| DELETE | /api/stores/{storeId}/areas/{areaId} | 删除区域 |

### 4.2 卡座管理 APIs
| Method | Path | Purpose |
|--------|------|---------|
| GET | /api/booths | 获取卡座列表（分页） |
| GET | /api/booths/{id} | 获取卡座详情 |
| POST | /api/booths | 创建卡座 |
| PUT | /api/booths/{id} | 更新卡座 |
| DELETE | /api/booths/{id} | 删除卡座 |
| POST | /api/booths/upload | 上传实拍图 |

### 4.3 调配管理 APIs
| Method | Path | Purpose |
|--------|------|---------|
| POST | /api/transfers | 登记调配记录 |
| GET | /api/transfers/booth/{boothNo} | 查询卡座调配历史 |
| GET | /api/transfers/store/{storeId} | 查询门店调配记录 |
| GET | /api/transfers | 查询调配记录列表 |

### 4.4 资产统计 APIs
| Method | Path | Purpose |
|--------|------|---------|
| GET | /api/statistics/overview | 仪表盘概览统计 |
| GET | /api/statistics/store-assets | 门店资产汇总 |

## 5. Server Architecture Diagram

```mermaid
graph LR
    Client -->|HTTP| Controller
    Controller --> Service
    Service -->|业务逻辑| ServiceImpl
    ServiceImpl -->|数据库操作| Repository
    Repository -->|MyBatis-Plus| MySQL
    ServiceImpl -->|缓存| RedisTemplate
```

## 6. Data Model

### 6.1 Data Model Definition

```mermaid
erDiagram
    STORE {
        bigint id PK "主键"
        varchar store_name "门店名称"
        varchar store_code "门店编码"
        varchar address "地址"
        bigint parent_id "上级门店ID"
        tinyint is_deleted "是否删除"
        datetime created_at "创建时间"
        datetime updated_at "更新时间"
    }
    
    AREA {
        bigint id PK "主键"
        bigint store_id FK "门店ID"
        varchar area_name "区域名称"
        varchar area_code "区域编码"
        tinyint is_deleted "是否删除"
        datetime created_at "创建时间"
        datetime updated_at "更新时间"
    }
    
    BOOTH {
        bigint id PK "主键"
        varchar booth_no UK "卡座编号"
        varchar material "材质"
        varchar dimensions "尺寸规格"
        varchar image_url "实拍图URL"
        bigint current_store_id FK "当前门店ID"
        bigint current_area_id FK "当前区域ID"
        bigint initial_store_id FK "初始门店ID"
        bigint initial_area_id FK "初始区域ID"
        tinyint is_deleted "是否删除"
        datetime created_at "创建时间"
        datetime updated_at "更新时间"
    }
    
    TRANSFER_RECORD {
        bigint id PK "主键"
        varchar booth_no FK "卡座编号"
        bigint from_store_id FK "调出门店ID"
        bigint from_area_id FK "调出区域ID"
        bigint to_store_id FK "调入门店ID"
        bigint to_area_id FK "调入区域ID"
        date transfer_date "调配日期"
        varchar remark "备注"
        varchar operator "操作人"
        datetime created_at "创建时间"
    }
    
    STORE ||--o{ AREA : contains
    STORE ||--o{ BOOTH : has
    AREA ||--o{ BOOTH : belongs_to
    BOOTH ||--o{ TRANSFER_RECORD : has_history
    STORE ||--o{ TRANSFER_RECORD : transfers_from
    STORE ||--o{ TRANSFER_RECORD : transfers_to
```

### 6.2 Data Definition Language

#### 门店表 (store)
```sql
CREATE TABLE store (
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
```

#### 区域表 (area)
```sql
CREATE TABLE area (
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
```

#### 卡座表 (booth)
```sql
CREATE TABLE booth (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    booth_no VARCHAR(50) UNIQUE NOT NULL COMMENT '卡座编号',
    material VARCHAR(50) COMMENT '材质',
    dimensions VARCHAR(100) COMMENT '尺寸规格',
    image_url VARCHAR(500) COMMENT '实拍图URL',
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
```

#### 调配记录表 (transfer_record)
```sql
CREATE TABLE transfer_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    booth_no VARCHAR(50) NOT NULL COMMENT '卡座编号',
    from_store_id BIGINT NOT NULL COMMENT '调出门店ID',
    from_area_id BIGINT COMMENT '调出区域ID',
    to_store_id BIGINT NOT NULL COMMENT '调入门店ID',
    to_area_id BIGINT COMMENT '调入区域ID',
    transfer_date DATE NOT NULL COMMENT '调配日期',
    remark VARCHAR(500) COMMENT '备注',
    operator VARCHAR(50) COMMENT '操作人',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_booth_no (booth_no),
    INDEX idx_from_store_id (from_store_id),
    INDEX idx_to_store_id (to_store_id),
    INDEX idx_transfer_date (transfer_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='调配记录表';
```

### 6.3 Redis 缓存设计

| Cache Key | Value | TTL | Description |
|-----------|-------|-----|-------------|
| booth:dimensions | JSON数组 | 7天 | 卡座尺寸规格清单 |
| booth:store:{storeId} | JSON数组 | 1小时 | 门店卡座列表 |
| store:tree | JSON对象 | 1小时 | 门店树形结构 |

### 6.4 Docker Compose 配置

```yaml
version: '3.8'
services:
  mysql:
    image: mysql:8.0
    ports:
      - "3345:3306"
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: booth_management
    command: --skip-log-bin
    volumes:
      - mysql_data:/var/lib/mysql

  redis:
    image: redis:7.0
    ports:
      - "6418:6379"
    volumes:
      - redis_data:/data

  backend:
    build: ./backend
    ports:
      - "8129:8129"
    depends_on:
      - mysql
      - redis
    environment:
      SPRING_DATASOURCE_URL: jdbc:mysql://mysql:3306/booth_management?useSSL=false&serverTimezone=Asia/Shanghai
      SPRING_REDIS_HOST: redis
      SPRING_REDIS_PORT: 6379

  frontend:
    build: ./frontend
    ports:
      - "8119:80"
    depends_on:
      - backend

volumes:
  mysql_data:
  redis_data:
```
