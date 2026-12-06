-- 承脉 KinLine 家谱业务表（MySQL 8）
-- 依赖 RuoYi-Vue-Plus 基础表：先执行 ry_vue_5.X.sql，再执行本文件。
-- 所有业务表带 genealogy_id，按谱隔离。

SET NAMES utf8mb4;

drop table if exists `gen_genealogy`;
create table `gen_genealogy` (
  `genealogy_id` bigint not null comment '主键',
  `surname` varchar(16) not null comment '姓氏',
  `name` varchar(64) not null comment '谱名',
  `hall_name` varchar(255) comment '堂号',
  `ancestral_home` varchar(255) comment '祖籍',
  `founder_person_id` bigint comment '始祖人物ID',
  `preface` text comment '谱序',
  `family_motto` text comment '家训',
  `comment_enabled` tinyint(1) default 1 comment '是否允许评论（提审期可关闭）',
  `del_flag` char(1) default '0' comment '删除标志（0 存在 1 删除）',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`genealogy_id`)
) engine=InnoDB default charset=utf8mb4 comment='家谱';

drop table if exists `gen_person`;
create table `gen_person` (
  `person_id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `name` varchar(64) not null comment '姓名',
  `gender` char(1) comment '性别（1男 2女）',
  `generation` int comment '世代号，按父亲自动 +1',
  `sibling_order` int default 1 comment '同辈排行：同父母子女不分男女统一排序',
  `birth_solar` date comment '出生公历日期',
  `birth_lunar_year` int comment '出生农历年',
  `birth_lunar_month` int comment '出生农历月',
  `birth_lunar_day` int comment '出生农历日',
  `birth_lunar_leap` tinyint(1) default 0 comment '是否闰月出生',
  `birth_precision` varchar(255) comment '出生日期精度（exact 精确 / year 只知年份 / approx 约 / unknown 不详）',
  `birth_text` varchar(255) comment '出生日期展示文字，如「约 1940 年」',
  `death_solar` date comment '去世公历日期',
  `death_precision` varchar(255) comment '去世日期精度',
  `death_text` varchar(255) comment '去世日期展示文字',
  `alive` tinyint(1) default 1 comment '是否在世',
  `member_type` varchar(255) comment '本宗/配偶标记（clan 本宗 / spouse 嫁入配偶 / son_in_law 女婿）',
  `maiden_father_name` varchar(255) comment '娘家：父亲姓名（嫁入配偶）',
  `maiden_native_place` varchar(255) comment '娘家：籍贯（嫁入配偶）',
  `children_note` varchar(500) comment '子女简述（仅女儿可填，纯文本，不进族谱树）',
  `residence` varchar(255) comment '居住地',
  `biography` text comment '生平',
  `avatar_media_id` bigint comment '头像媒体ID',
  `birthday_hidden` tinyint(1) default 0 comment '本人隐藏生日：不展示、不推送生日提醒',
  `source_note` varchar(255) comment '信息来源，如「三叔公口述」',
  `pending_verify` tinyint(1) default 0 comment '待核实',
  `del_flag` char(1) default '0' comment '删除标志（0 存在 1 删除）',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`person_id`),
  key idx_person_genealogy (genealogy_id, generation)
) engine=InnoDB default charset=utf8mb4 comment='人物';

drop table if exists `gen_union`;
create table `gen_union` (
  `union_id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `person_a_id` bigint comment '一方（本宗）人物ID',
  `person_b_id` bigint comment '另一方人物ID',
  `union_type` varchar(255) comment '类型（primary 元配 / successor 继配）',
  `seq` int comment '顺序',
  `del_flag` char(1) default '0' comment '删除标志（0 存在 1 删除）',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`union_id`),
  key idx_union_genealogy (genealogy_id)
) engine=InnoDB default charset=utf8mb4 comment='婚姻';

drop table if exists `gen_parent_child`;
create table `gen_parent_child` (
  `id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `parent_id` bigint comment '父/母人物ID',
  `child_id` bigint comment '子女人物ID',
  `union_id` bigint comment '所属婚姻ID',
  `relation_type` varchar(255) comment '类型（birth 亲生 / adopted 过继 / foster 收养）',
  `del_flag` char(1) default '0' comment '删除标志（0 存在 1 删除）',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`id`),
  key idx_pc_genealogy (genealogy_id),
  key idx_pc_child (child_id)
) engine=InnoDB default charset=utf8mb4 comment='亲子关系';

drop table if exists `gen_media`;
create table `gen_media` (
  `media_id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `person_id` bigint comment '人物ID',
  `oss_id` bigint comment '对象存储记录ID（sys_oss）',
  `storage_path` varchar(255) comment '本地存储相对路径（不用云存储时）',
  `audit_status` varchar(255) comment '审核状态（pending / approved / rejected）',
  `del_flag` char(1) default '0' comment '删除标志（0 存在 1 删除）',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`media_id`)
) engine=InnoDB default charset=utf8mb4 comment='人物媒体';

drop table if exists `gen_member`;
create table `gen_member` (
  `member_id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `openid` varchar(255) comment '微信 openid',
  `unionid` varchar(255) comment '微信 unionid',
  `nickname` varchar(255) comment '微信昵称',
  `person_id` bigint comment '绑定人物ID（唯一真源，同谱唯一）',
  `role` varchar(255) comment '角色（owner 谱主 / editor 编修 / member 族人）',
  `join_status` varchar(255) comment '加入状态（pending / approved / rejected）',
  `apply_type` varchar(255) comment '申请方式（claim 认领已有节点 / create 谱中暂无我）',
  `apply_payload` json comment '「谱中暂无我」申请内容 JSON',
  `del_flag` char(1) default '0' comment '删除标志（0 存在 1 删除）',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`member_id`),
  unique key uk_member_openid (genealogy_id, openid),
  unique key uk_member_person (genealogy_id, person_id)
) engine=InnoDB default charset=utf8mb4 comment='家谱成员';

drop table if exists `gen_change_request`;
create table `gen_change_request` (
  `request_id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `anchor_person_id` bigint comment '锚点人物ID',
  `payload` json comment '微批次变更 JSON（可含新增配偶、多名子女及临时引用）',
  `submitter_member_id` bigint comment '提交人成员ID',
  `reviewer_member_id` bigint comment '审核人成员ID',
  `status` varchar(255) comment '状态（pending / approved / rejected）',
  `review_comment` varchar(500) comment '审核意见',
  `reviewed_time` datetime comment '审核时间',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`request_id`),
  key idx_cr_status (genealogy_id, status)
) engine=InnoDB default charset=utf8mb4 comment='修改申请（微批次）';

drop table if exists `gen_audit_log`;
create table `gen_audit_log` (
  `log_id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `operator_member_id` bigint comment '操作人成员ID',
  `target_table` varchar(255) comment '目标表',
  `target_id` bigint comment '目标记录ID',
  `action` varchar(255) comment '操作（insert / update / delete）',
  `before_snapshot` json comment '修改前快照 JSON',
  `after_snapshot` json comment '修改后快照 JSON',
  `change_request_id` bigint comment '来源修改申请ID',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`log_id`)
) engine=InnoDB default charset=utf8mb4 comment='修订记录';

drop table if exists `gen_post`;
create table `gen_post` (
  `post_id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `author_member_id` bigint comment '发布人成员ID（谱主）',
  `title` varchar(128) comment '标题',
  `content` text comment '正文',
  `images` json comment '图片 ossId 列表 JSON',
  `audit_status` varchar(255) comment '内容安全状态',
  `like_count` int default 0 comment '点赞数',
  `comment_count` int default 0 comment '评论数',
  `del_flag` char(1) default '0' comment '删除标志（0 存在 1 删除）',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`post_id`),
  key idx_post_genealogy (genealogy_id, create_time)
) engine=InnoDB default charset=utf8mb4 comment='家族通知';

drop table if exists `gen_comment`;
create table `gen_comment` (
  `comment_id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `post_id` bigint comment '通知ID',
  `member_id` bigint comment '评论人成员ID',
  `content` text comment '内容',
  `audit_status` varchar(255) comment '内容安全状态',
  `del_flag` char(1) default '0' comment '删除标志（0 存在 1 删除）',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`comment_id`),
  key idx_comment_post (post_id)
) engine=InnoDB default charset=utf8mb4 comment='通知评论';

drop table if exists `gen_post_like`;
create table `gen_post_like` (
  `id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `post_id` bigint comment '通知ID',
  `member_id` bigint comment '点赞人成员ID',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`id`),
  unique key uk_like (post_id, member_id)
) engine=InnoDB default charset=utf8mb4 comment='通知点赞';

drop table if exists `gen_blessing`;
create table `gen_blessing` (
  `blessing_id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `person_id` bigint comment '追思对象（已故人物）ID',
  `member_id` bigint comment '族人成员ID',
  `blessing_type` varchar(255) comment '类型（flower 献花 / lamp 点亮心灯 / message 寄语）',
  `message` varchar(500) comment '寄语内容',
  `audit_status` varchar(255) comment '内容安全状态',
  `del_flag` char(1) default '0' comment '删除标志（0 存在 1 删除）',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`blessing_id`),
  key idx_blessing_person (person_id)
) engine=InnoDB default charset=utf8mb4 comment='追思';

drop table if exists `gen_reminder_sub`;
create table `gen_reminder_sub` (
  `sub_id` bigint not null comment '主键',
  `genealogy_id` bigint not null comment '家谱ID',
  `member_id` bigint comment '成员ID',
  `openid` varchar(255) comment '微信 openid',
  `template_id` varchar(255) comment '订阅消息模板ID',
  `remaining` int default 0 comment '剩余可推送次数',
  `create_dept` bigint comment '创建部门',
  `create_by` bigint comment '创建者',
  `create_time` datetime comment '创建时间',
  `update_by` bigint comment '更新者',
  `update_time` datetime comment '更新时间',
  primary key (`sub_id`),
  unique key uk_sub (member_id, template_id)
) engine=InnoDB default charset=utf8mb4 comment='订阅消息额度';

-- ----------------------------
-- 清理 RuoYi 自带、承脉已删除对应模块的菜单：
-- PLUS官网外链(4)、测试菜单(5，示例模块)、租户管理(6，已关闭多租户)、Admin监控(117)、任务调度中心(120)
-- ----------------------------
create table tmp_kl_menu (menu_id bigint primary key);
insert into tmp_kl_menu select menu_id from sys_menu where menu_id in (4, 5, 6, 117, 120);
insert ignore into tmp_kl_menu select menu_id from sys_menu where parent_id in (4, 5, 6, 117, 120);
insert ignore into tmp_kl_menu select m.menu_id from sys_menu m join (select menu_id from tmp_kl_menu) t on m.parent_id = t.menu_id;
delete from sys_role_menu where menu_id in (select menu_id from tmp_kl_menu);
delete from sys_menu where menu_id in (select menu_id from tmp_kl_menu);
drop table tmp_kl_menu;

-- ----------------------------
-- 家谱管理菜单（排在系统管理之前）
-- ----------------------------
insert into sys_menu values('20000', '家谱管理',       '0',     '0', 'genealogy', null,                  '', 1, 0, 'M', '0', '0', '',                       'tree',    103, 1, sysdate(), null, null, '家谱管理目录');
insert into sys_menu values('20010', '人物与成员管理', '20000', '1', 'person',    'kinline/person/index', '', 1, 0, 'C', '0', '0', 'kinline:person:list',    'peoples', 103, 1, sysdate(), null, null, '人物与成员管理菜单');
insert into sys_menu values('20011', '人物查询',       '20010', '1', '', '', '', 1, 0, 'F', '0', '0', 'kinline:person:query',   '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20012', '人物新增',       '20010', '2', '', '', '', 1, 0, 'F', '0', '0', 'kinline:person:add',     '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20013', '人物修改',       '20010', '3', '', '', '', 1, 0, 'F', '0', '0', 'kinline:person:edit',    '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20014', '人物删除',       '20010', '4', '', '', '', 1, 0, 'F', '0', '0', 'kinline:person:remove',  '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20015', '名录导出',       '20010', '5', '', '', '', 1, 0, 'F', '0', '0', 'kinline:person:export',  '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20020', '家谱设置修改',   '20000', '9', '', '', '', 1, 0, 'F', '0', '0', 'kinline:genealogy:edit', '#', 103, 1, sysdate(), null, null, '评论开关等家谱级设置');

-- 家谱管理的其余页面
insert into sys_menu values('20030', '家谱基础信息',   '20000', '0', 'info',    'kinline/genealogy/index', '', 1, 0, 'C', '0', '0', 'kinline:genealogy:query', 'education', 103, 1, sysdate(), null, null, '家谱基础信息与生日提醒');
insert into sys_menu values('20040', '认领与修改审核', '20000', '2', 'audit',   'kinline/audit/index',     '', 1, 0, 'C', '0', '0', 'kinline:audit:list',      'checkbox',  103, 1, sysdate(), null, null, '族人加入与资料修改审核');
insert into sys_menu values('20041', '审核操作',       '20040', '1', '', '', '', 1, 0, 'F', '0', '0', 'kinline:audit:review',    '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20050', '通知与追思管理', '20000', '3', 'content', 'kinline/content/index',   '', 1, 0, 'C', '0', '0', 'kinline:content:list',    'message',   103, 1, sysdate(), null, null, '家族通知、评论、追思寄语');
insert into sys_menu values('20051', '发布通知',       '20050', '1', '', '', '', 1, 0, 'F', '0', '0', 'kinline:content:edit',    '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20052', '删除内容',       '20050', '2', '', '', '', 1, 0, 'F', '0', '0', 'kinline:content:remove',  '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20060', '修订日志回滚',   '20000', '4', 'log',     'kinline/log/index',       '', 1, 0, 'C', '0', '0', 'kinline:log:list',        'log',       103, 1, sysdate(), null, null, '修订日志与回滚');
insert into sys_menu values('20061', '回滚',           '20060', '1', '', '', '', 1, 0, 'F', '0', '0', 'kinline:log:rollback',    '#', 103, 1, sysdate(), null, null, '');
