-- =============================================================
-- 悦居·全国租房平台  答辩演示脚本（第 1-5 题）
-- 用法：Workbench 连上本地 3306（连接名 web）→ 打开本文件
--       → Ctrl+A 全选 → 点闪电执行（一定一次性全选执行）
-- 说明：Q3 用"事务 + 回滚"，删掉的数据会自动还原，不会破坏演示库
-- =============================================================

USE yueju_rental;

-- ---------- 【开场 0】先看家底：21 张表、925 条房源、8 条日志 ----------
SELECT COUNT(*) AS table_count
FROM information_schema.tables WHERE table_schema = 'yueju_rental';
SELECT COUNT(*) AS house_total FROM house;
SELECT COUNT(*) AS log_total FROM operation_log;

-- ---------- 【Q1】Redis：库里找不到任何"会话/token"表 ----------
-- 讲解：登录态不存库，靠 JWT 自证，所以 Redis 挂了登录不受影响
SELECT COUNT(*) AS session_tables
FROM information_schema.tables
WHERE table_schema = 'yueju_rental'
  AND (table_name LIKE '%token%' OR table_name LIKE '%session%');

-- ---------- 【Q2】房源列表：筛选 + 排序 + 分页，用 SQL 直接复现 ----------
-- 讲解：页面传 city=dalian & roomCount=2 & 2000-4000 & sort=price_asc
SELECT COUNT(*) AS total_matched
FROM house
WHERE city_code = 'dalian' AND status = 1
  AND room_count = 2 AND monthly_rent BETWEEN 2000 AND 4000;

-- 第 1 页：LIMIT 5 OFFSET 0（按租金升序，租金相同按 id 升序，保证翻页不重复）
SELECT id, title, monthly_rent, area
FROM house
WHERE city_code = 'dalian' AND status = 1
  AND room_count = 2 AND monthly_rent BETWEEN 2000 AND 4000
ORDER BY monthly_rent ASC, id ASC
LIMIT 5 OFFSET 0;

-- 第 2 页：LIMIT 5 OFFSET 5
SELECT id, title, monthly_rent, area
FROM house
WHERE city_code = 'dalian' AND status = 1
  AND room_count = 2 AND monthly_rent BETWEEN 2000 AND 4000
ORDER BY monthly_rent ASC, id ASC
LIMIT 5 OFFSET 5;

-- ---------- 【Q3】删除：删一条真实房源，数据库说删了 1 行 ----------
-- 讲解：1 行 = 真删到；回滚后数据还在，演示不破坏数据
SET @target := (SELECT id FROM house ORDER BY id LIMIT 1);
SELECT @target AS demo_house_id;

START TRANSACTION;
DELETE FROM house WHERE id = @target;
SELECT ROW_COUNT() AS affected_rows_when_exists;   -- 预期 1
ROLLBACK;

-- 再删一个不存在的编号：返回 0 行，而且不报错（重点！）
START TRANSACTION;
DELETE FROM house WHERE id = 99999999;
SELECT ROW_COUNT() AS affected_rows_when_missing;  -- 预期 0
ROLLBACK;

-- 回滚之后数据仍在
SELECT COUNT(*) AS house_total_after_rollback FROM house;
SELECT COUNT(*) AS target_still_there FROM house WHERE id = @target;

-- 操作日志表：谁、在什么时候、对什么做了什么
SELECT id, admin_id, module, action, target_id, detail, create_time
FROM operation_log ORDER BY id DESC LIMIT 5;

-- 把日志和操作人串起来（可现场说明"留痕能追溯到人"）
SELECT l.action, l.target_id, a.username AS operator, l.create_time
FROM operation_log l LEFT JOIN admin a ON a.id = l.admin_id
ORDER BY l.id DESC LIMIT 5;

-- ---------- 【Q4】JWT：库里只存账号 + BCrypt 密码哈希 ----------
-- 讲解：$2a$10$ 开头就是 BCrypt；密码不可逆，Token 不落库
SELECT id, username, LEFT(password, 7) AS pwd_prefix, create_time FROM admin;
SELECT COUNT(*) AS tenant_total FROM tenant_user;
SELECT id, username, LEFT(password, 7) AS pwd_prefix FROM tenant_user LIMIT 3;

-- ---------- 【Q5】上传：字段是 varchar，存的是"地址字符串"不是文件 ----------
-- 讲解：varchar 存不了二进制；演示数据用 assets/ 相对路径，真实上传写 /api/uploads/<uuid>.jpg
SHOW COLUMNS FROM house LIKE '%img%';
SELECT id, cover_img, LEFT(gallery, 70) AS gallery_head FROM house LIMIT 3;
SELECT id, title, LEFT(image_url, 50) AS image_url FROM banner LIMIT 3;

-- 当前库里没有上传图（演示数据都是内置素材），上传接口是给后台增改房源用的
SELECT COUNT(*) AS uploaded_house_covers
FROM house WHERE cover_img LIKE '/api/uploads/%';

-- ---------- 收尾：五题演示完毕 ----------
SELECT 'demo finished' AS status;