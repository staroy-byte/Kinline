# 承脉 KinLine

一个家族的私有家谱微信小程序。界面设计稿在 [stitch/](stitch/)。

## 目录

| 目录 | 内容 |
| --- | --- |
| `backend/` | 后端，RuoYi-Vue-Plus 5.6.2（Spring Boot 3 + Java 17）。家谱业务在 `ruoyi-modules/kinline-genealogy` |
| `backend/script/sql/` | `ry_vue_5.X.sql`（RuoYi 基础表）和 `kinline.sql`（家谱业务表） |
| `admin-ui/` | 管理后台前端（plus-ui，Vue 3 + Element Plus），给我们运维用 |
| `miniapp/` | 微信小程序（uni-app + Vue 3 + TypeScript） |
| `deploy/` | Docker Compose 单机部署：Nginx（含管理后台）、应用、MySQL、Redis |
| `stitch/` | Stitch 界面设计稿 |

上游来源和本地改动见 [UPSTREAM.md](UPSTREAM.md)。

## 本地开发

后端（本机不需要装 Java，用 Docker 编译）：

```bash
cd backend
docker run --rm -v "$PWD":/src -v "$HOME/.m2":/root/.m2 -w /src maven:3.9.9-eclipse-temurin-17 mvn -B -P dev package -pl ruoyi-admin -am
```

小程序：

```bash
cd miniapp
cp .env.example .env.development
npm install
npm run dev:mp-weixin
```

然后用微信开发者工具打开 `miniapp/dist/dev/mp-weixin`。

## 部署

```bash
cd deploy
cp .env.example .env   # 填写数据库、Redis、JWT 密钥和微信参数
docker compose up -d --build
```

首次启动时 MySQL 会自动执行两个 SQL 文件建库建表。HTTPS 证书和已备案域名由客户准备，配置在 `deploy/nginx/nginx.conf`。

## 当前进度

只有骨架：业务表、实体和 Mapper、整谱查询接口、农历生日换算（含单元测试）、生日提醒定时任务占位、小程序页面占位。小程序登录、认领审核、称谓计算、通知、追思、生日推送都还没实现。
