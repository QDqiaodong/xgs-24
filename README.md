# 连锁便利店休闲卡座门店区域调配追溯系统

## 项目简介

本系统用于连锁便利店后勤统一管理休闲卡座，支持跨门店调配登记、单件全周期追溯、门店资产分组汇总，以及跨门店卡座「交接批次」能力：

- 调出门店可把多件卡座组成一张待交接批次，发起时逐件保存来源门店、来源区域、发起时状态快照；
- 已属于其他未结束批次、维修中、已停用的卡座不能加入，同批不允许重复编号；
- 批次发出后调出方不能再增删卡座或修改目标门店；接收方尚未处理任何单件前可整批撤回并恢复卡座；
- 接收方逐件核验：接收须选择目标区域（卡座当前位置切到目标门店/区域），拒收须填写原因（卡座保留原门店），支持部分接收/部分拒收；
- 每件都有明确结果后批次自动收口，收口结果为「全部接收 / 全部拒收 / 部分完成」；
- 批次列表支持按来源门店、目标门店、状态筛选并显示已处理/总件数；单件追溯页可查看所属批次与处理结果；
- 批次状态、单件去向、追溯记录在数据库行锁 + 乐观锁下保证并发一致，旧的单件调配记录与历史数据无需迁移即可正常读取（应用启动自动补齐新表/新列，不清库）。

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
