# 承脉 KinLine

面向单个家族的私有家谱微信小程序：族人在手机上查看族谱、认领自己、补充资料，由谱主审核后入谱。规模按一个家族约 500 人、5 代设计，自己的服务器部署，非族人看不到任何内容。

> 项目在开发中，目前只完成了骨架，见文末「当前进度」。

## 界面截图

### 小程序（设计稿）

小程序按以下设计稿开发中，图中人物和数据均为示例。

| 首页 | 族谱树 | 人物详情 | 称谓计算 | 缅怀追思 |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/mp_01_home.png" width="160"> | <img src="docs/screenshots/mp_02_family_tree.png" width="160"> | <img src="docs/screenshots/mp_03_person_living.png" width="160"> | <img src="docs/screenshots/mp_06_relationship_calc.png" width="160"> | <img src="docs/screenshots/mp_05_memorial.png" width="160"> |

更多页面见 [stitch/](stitch/)。

### 管理后台

基于 RuoYi-Vue-Plus，下图为 Docker Compose 部署后的实际运行截图；家谱数据管理页面开发中。

| 登录 | 用户管理 |
| :---: | :---: |
| <img src="docs/screenshots/admin_login.jpg" width="420"> | <img src="docs/screenshots/admin_user.png" width="420"> |

## 计划功能

- **族谱树**：按代展示整部谱，点人物查看详情；嫁入配偶记录娘家信息，女儿入谱一代，其子女以文字简述。
- **族人协作**：族人认领自己或申请入谱，录入和修改资料都要谱主审核。
- **称谓计算**：任选两人，算出「堂兄」「表姑」这类称呼。
- **农历生日提醒**：按农历生日自动换算公历日期，通过微信订阅消息提醒直系亲属。
- **家族通知**：谱主发布通知，族人可以点赞、评论。
- **祈福追思**：为已故先人献花、点亮心灯、寄语留言。

## 技术栈

| 部分 | 技术 |
| --- | --- |
| 小程序 | uni-app + Vue 3 + TypeScript |
| 后端 | RuoYi-Vue-Plus 5.6.2（Spring Boot 3、Java 17、MyBatis-Plus、Sa-Token） |
| 管理后台 | plus-ui（Vue 3 + Element Plus） |
| 农历 | lunar-java |
| 部署 | Docker Compose：Nginx、应用、MySQL 8、Redis 7 |

## 目录

| 目录 | 内容 |
| --- | --- |
| `backend/` | 后端。家谱业务在 `ruoyi-modules/kinline-genealogy` |
| `backend/script/sql/` | `ry_vue_5.X.sql`（RuoYi 基础表）和 `kinline.sql`（家谱业务表） |
| `admin-ui/` | 管理后台前端，运维用 |
| `miniapp/` | 微信小程序 |
| `deploy/` | Docker Compose 部署文件 |
| `stitch/` | 界面设计稿 |

上游来源和本地改动见 [UPSTREAM.md](UPSTREAM.md)。

## 本地测试

用 Docker Compose 在本机起整套服务（端口 8080），再导入样例家族数据：

```bash
cd deploy
cp .env.example .env   # 本地测试把 KINLINE_HTTP_PORT 改成 8080，密码随便填
docker compose up -d --build
docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" kinline' < ../backend/script/sql/dev_seed.sql
```

- 管理后台：<http://localhost:8080>，默认账号 `admin` / `admin123`
- 接口：`http://localhost:8080/prod-api/...`
- 小程序 H5 预览：`cd miniapp && cp .env.example .env.development && npm install && npm run dev:h5`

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

首次启动时 MySQL 会自动执行两个 SQL 文件建表。小程序后端必须使用已备案域名的 HTTPS，证书配置在 `deploy/nginx/nginx.conf`。上线前务必按 [UPSTREAM.md](UPSTREAM.md) 更换默认密钥和管理员密码。

## 当前进度

已完成骨架，并验证了 Docker Compose 整套部署：业务表、实体和 Mapper、整谱查询接口、农历生日换算（含单元测试）、小程序页面占位。小程序登录、认领审核、称谓计算、通知、追思、生日推送还在开发中。

## 承接开发

我们承接各类小程序和配套后台的定制开发：

- 微信小程序，以及基于 uni-app 的多端应用（小程序、H5、App）
- Spring Boot / RuoYi 管理后台和业务接口
- 从需求梳理、界面设计、开发到服务器部署的全流程交付

家谱、社群、预约、会员、企业内部工具等需求都可以聊。

联系邮箱：**staroy@gmail.com**
