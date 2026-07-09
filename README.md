# 连锁便利店休闲卡座门店区域调配追溯系统

## 项目简介

本系统用于连锁便利店后勤统一管理休闲卡座，支持跨门店调配登记、单件全周期追溯和门店资产分组汇总。

## 技术栈

- 前端：Vue 3、Vite、TypeScript、Element Plus、Tailwind CSS
- 后端：Spring Boot 3.3、JDK 17、MyBatis Plus、Redis
- 数据库：MySQL 8.0
- 部署：Docker Compose

## 端口说明

| 服务 | 地址或端口 |
| --- | --- |
| 前端访问地址 | http://localhost:8234 |
| 后端 API 地址 | http://localhost:8334/api |
| MySQL | 127.0.0.1:3534 |
| Redis | 127.0.0.1:6634 |

端口统一维护在根目录 `.env`，示例配置见 `.env.example`。

## 启动方式

```bash
cd /Users/Admin/Desktop/solo-0601/xgs-0701/xgs-组1/xgs-24
docker compose up -d --build
```

## 单独编译验证

```bash
cd backend
mvn compile -q
```

```bash
cd frontend
npm ci
npm run build
```

## Docker 构建说明

Docker Compose 使用固定端口并绑定 `127.0.0.1`；后端容器端口由 `SERVER_PORT=${BACKEND_PORT}` 注入，前后端镜像构建保留依赖缓存层。

## 常见问题

- 后端编译失败时先执行 `mvn -version` 检查 JDK，再检查 Lombok、Maven 编译插件和 `pom.xml` 是否被忽略。
- 前端构建失败时优先按实际报错检查 import 路径、导出名、Vite 代理端口和 TypeScript 构建错误。
- 页面中文乱码时检查源码、SQL 初始化脚本、数据库字符集、连接串编码和已有 Docker volume 数据；初始化 SQL 已增加 `SET NAMES utf8mb4;`。
