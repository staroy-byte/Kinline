# 上游来源

| 目录 | 上游仓库 | 版本 | 提交 | 许可证 |
| --- | --- | --- | --- | --- |
| `backend/` | https://github.com/dromara/RuoYi-Vue-Plus | v5.6.2 | 8136a0191a2258c0e1b36a8146a1c5ebc070c139 | MIT |
| `admin-ui/` | https://gitee.com/JavaLionLi/plus-ui | v5.6.2-v2.6.2 | d0d451967676707021b9857df529c395b27e90a7 | MIT |
| `miniapp/` | https://github.com/dcloudio/uni-preset-vue（vite-ts 分支模板） | — | — | — |

保留了上游的 LICENSE 文件，未导入上游 Git 历史。

## 本地改动

后端：
- 删除 `ruoyi-demo`、`ruoyi-workflow`、`ruoyi-job` 模块和整个 `ruoyi-extend`（监控中心、SnailJob 服务），以及对应 SQL；定时任务改用 Spring `@Scheduled`。
- 去掉 `spring-boot-admin` 客户端依赖；actuator 只暴露 health、info，Nginx 拦截外网访问。
- 关闭多租户（`tenant.enable: false`），承脉只服务一个家族。
- 数据库、Redis、JWT 密钥、actuator 密码、微信小程序参数改为环境变量（`KINLINE_*`）。
- 新增 `ruoyi-modules/kinline-genealogy` 家谱业务模块和 `script/sql/kinline.sql`。
- 登录欢迎语改为「欢迎登录承脉管理后台」（`AuthController`）。
- `ry_vue_5.X.sql` 开头加了 `SET NAMES utf8mb4;`，否则 MySQL 容器初始化时中文数据会报 Data too long。

管理后台：只改了标题。

小程序：只保留微信小程序和 H5 预览的依赖，页面按 `stitch/` 设计稿建立占位。

## 上线前必须处理

- 接口加密 RSA 密钥对（`application.yml` 的 `api-decrypt` 与 `admin-ui/.env.*` 的 `VITE_APP_RSA_*`）仍是上游公开的默认值，必须成对重新生成。
- 管理后台的默认账号密码（admin / admin123）必须修改；`VITE_APP_CLIENT_ID` 与 `sys_client` 表的客户端也建议更换。
