-- 承脉：本地测试用样例数据（虚构人物，与 stitch/ 设计稿一致）。不要在正式环境执行。
-- 用法：在 deploy 目录执行
--   docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" kinline' < ../backend/script/sql/dev_seed.sql
SET NAMES utf8mb4;

-- 清掉上次测试留下的互动数据和成员（开发登录会自动重建成员）
delete from gen_post_like where genealogy_id = 1;
delete from gen_comment where genealogy_id = 1;
delete from gen_post where genealogy_id = 1;
delete from gen_blessing where genealogy_id = 1;
delete from gen_change_request where genealogy_id = 1;
delete from gen_audit_log where genealogy_id = 1;
delete from gen_member where genealogy_id = 1;
delete from gen_parent_child where genealogy_id = 1;
delete from gen_union where genealogy_id = 1;
delete from gen_person where genealogy_id = 1;
delete from gen_genealogy where genealogy_id = 1;

insert into gen_genealogy (genealogy_id, surname, name, hall_name, ancestral_home, founder_person_id, comment_enabled)
values (1, '李', '李氏家谱', '陇西堂', '福建泉州', 1001, 1);

-- member_type：clan 本宗，spouse 嫁入配偶；union_type primary 元配；relation_type birth 亲生
insert into gen_person (person_id, genealogy_id, name, gender, generation, sibling_order,
  birth_lunar_year, birth_lunar_month, birth_lunar_day, alive, death_text, member_type,
  maiden_father_name, maiden_native_place, children_note, residence) values
 (1001, 1, '李崇山', 'M', 1, 1,    1880, 3, 12, 0, '民国三十年', 'clan',  null, null, null, null),
 (1002, 1, '黄氏',   'F', 1, null, 1883, 6, 2,  0, '不详',       'spouse', '黄德茂', '泉州晋江', null, null),
 (1011, 1, '李德福', 'M', 2, 1,    1905, 2, 20, 0, '1978 年',    'clan',  null, null, null, null),
 (1012, 1, '陈氏',   'F', 2, null, 1908, 9, 9,  0, '1985 年',    'spouse', '陈有道', '泉州南安', null, null),
 (1013, 1, '李德昌', 'M', 2, 2,    1909, 4, 5,  0, '1990 年',    'clan',  null, null, null, null),
 (1021, 1, '李宗盛', 'M', 3, 1,    1946, 11, 8, 1, null,         'clan',  null, null, null, '泉州'),
 (1022, 1, '李宗礼', 'M', 3, 2,    1949, 5, 16, 1, null,         'clan',  null, null, null, '厦门'),
 (1023, 1, '李秀琴', 'F', 3, 3,    1952, 12, 12, 1, null,        'clan',  null, null, '长子王志远（1975），长女王志华（1978）', '福州'),
 (1031, 1, '李建国', 'M', 4, 1,    1970, 8, 15, 1, null,         'clan',  null, null, null, '泉州'),
 (1032, 1, '李文渊', 'M', 4, 2,    1973, 1, 6,  1, null,         'clan',  null, null, null, '上海'),
 (1033, 1, '林氏',   'F', 4, null, 1975, 7, 7,  1, null,         'spouse', '林国平', '泉州惠安', null, '上海'),
 (1041, 1, '李承润', 'M', 5, 1,    1998, 3, 3,  1, null,         'clan',  null, null, null, '上海'),
 (1042, 1, '李承泽', 'M', 5, 2,    2001, 10, 1, 1, null,         'clan',  null, null, null, '杭州'),
 (1043, 1, '李嘉琳', 'F', 5, 3,    2004, 4, 18, 1, null,         'clan',  null, null, null, '上海');

insert into gen_union (union_id, genealogy_id, person_a_id, person_b_id, union_type, seq) values
 (2001, 1, 1001, 1002, 'primary', 1),
 (2011, 1, 1011, 1012, 'primary', 1),
 (2032, 1, 1032, 1033, 'primary', 1);

-- 亲子关系：有配偶记录的，父母双方各一条
insert into gen_parent_child (id, genealogy_id, parent_id, child_id, union_id, relation_type) values
 (3001, 1, 1001, 1011, 2001, 'birth'), (3002, 1, 1002, 1011, 2001, 'birth'),
 (3003, 1, 1001, 1013, 2001, 'birth'), (3004, 1, 1002, 1013, 2001, 'birth'),
 (3011, 1, 1011, 1021, 2011, 'birth'), (3012, 1, 1012, 1021, 2011, 'birth'),
 (3013, 1, 1011, 1022, 2011, 'birth'), (3014, 1, 1012, 1022, 2011, 'birth'),
 (3015, 1, 1011, 1023, 2011, 'birth'), (3016, 1, 1012, 1023, 2011, 'birth'),
 (3021, 1, 1021, 1031, null, 'birth'),
 (3022, 1, 1021, 1032, null, 'birth'),
 (3031, 1, 1032, 1041, 2032, 'birth'), (3032, 1, 1033, 1041, 2032, 'birth'),
 (3033, 1, 1032, 1042, 2032, 'birth'), (3034, 1, 1033, 1042, 2032, 'birth'),
 (3035, 1, 1032, 1043, 2032, 'birth'), (3036, 1, 1033, 1043, 2032, 'birth');
