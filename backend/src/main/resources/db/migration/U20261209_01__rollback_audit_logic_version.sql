-- =============================================================
-- T1 回滚：移除审计字段、逻辑删除、乐观锁
-- 适用：V20261209_01__add_audit_logic_version.sql 之后
-- 注意：只回滚迁移新增的列；原有 create_time 不会删除
-- =============================================================
SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS campus_drop_column;
DELIMITER //
CREATE PROCEDURE campus_drop_column(IN p_table VARCHAR(64), IN p_column VARCHAR(64))
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND COLUMN_NAME = p_column
    ) THEN
        SET @ddl = CONCAT('ALTER TABLE `', p_table, '` DROP COLUMN `', p_column, '`');
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END //
DELIMITER ;

-- 迁移新增的 create_time（原 schema 中已有 create_time 的 6 张表不删）
CALL campus_drop_column('sys_menu',        'create_time');
CALL campus_drop_column('sys_user_role',   'create_time');
CALL campus_drop_column('sys_role_menu',   'create_time');
CALL campus_drop_column('org_dept',        'create_time');
CALL campus_drop_column('org_major',       'create_time');
CALL campus_drop_column('org_class',       'create_time');
CALL campus_drop_column('edu_course',      'create_time');
CALL campus_drop_column('hr_teacher',      'create_time');
CALL campus_drop_column('dorm_building',   'create_time');
CALL campus_drop_column('dorm_room',       'create_time');
CALL campus_drop_column('dorm_assignment', 'create_time');

-- 所有表移除 update_time/create_by/update_by/version
CALL campus_drop_column('sys_user',        'update_time');
CALL campus_drop_column('sys_user',        'create_by');
CALL campus_drop_column('sys_user',        'update_by');
CALL campus_drop_column('sys_user',        'version');
CALL campus_drop_column('sys_role',        'update_time');
CALL campus_drop_column('sys_role',        'create_by');
CALL campus_drop_column('sys_role',        'update_by');
CALL campus_drop_column('sys_role',        'version');
CALL campus_drop_column('sys_menu',        'update_time');
CALL campus_drop_column('sys_menu',        'create_by');
CALL campus_drop_column('sys_menu',        'update_by');
CALL campus_drop_column('sys_menu',        'version');
CALL campus_drop_column('sys_user_role',   'update_time');
CALL campus_drop_column('sys_user_role',   'create_by');
CALL campus_drop_column('sys_user_role',   'update_by');
CALL campus_drop_column('sys_user_role',   'version');
CALL campus_drop_column('sys_role_menu',   'update_time');
CALL campus_drop_column('sys_role_menu',   'create_by');
CALL campus_drop_column('sys_role_menu',   'update_by');
CALL campus_drop_column('sys_role_menu',   'version');
CALL campus_drop_column('org_dept',        'update_time');
CALL campus_drop_column('org_dept',        'create_by');
CALL campus_drop_column('org_dept',        'update_by');
CALL campus_drop_column('org_dept',        'version');
CALL campus_drop_column('org_major',       'update_time');
CALL campus_drop_column('org_major',       'create_by');
CALL campus_drop_column('org_major',       'update_by');
CALL campus_drop_column('org_major',       'version');
CALL campus_drop_column('org_class',       'update_time');
CALL campus_drop_column('org_class',       'create_by');
CALL campus_drop_column('org_class',       'update_by');
CALL campus_drop_column('org_class',       'version');
CALL campus_drop_column('stu_student',     'update_time');
CALL campus_drop_column('stu_student',     'create_by');
CALL campus_drop_column('stu_student',     'update_by');
CALL campus_drop_column('stu_student',     'version');
CALL campus_drop_column('edu_course',      'update_time');
CALL campus_drop_column('edu_course',      'create_by');
CALL campus_drop_column('edu_course',      'update_by');
CALL campus_drop_column('edu_course',      'version');
CALL campus_drop_column('edu_offering',    'update_time');
CALL campus_drop_column('edu_offering',    'create_by');
CALL campus_drop_column('edu_offering',    'update_by');
CALL campus_drop_column('edu_offering',    'version');
CALL campus_drop_column('edu_enrollment',  'update_time');
CALL campus_drop_column('edu_enrollment',  'create_by');
CALL campus_drop_column('edu_enrollment',  'update_by');
CALL campus_drop_column('edu_enrollment',  'version');
CALL campus_drop_column('hr_teacher',      'update_time');
CALL campus_drop_column('hr_teacher',      'create_by');
CALL campus_drop_column('hr_teacher',      'update_by');
CALL campus_drop_column('hr_teacher',      'version');
CALL campus_drop_column('dorm_building',   'update_time');
CALL campus_drop_column('dorm_building',   'create_by');
CALL campus_drop_column('dorm_building',   'update_by');
CALL campus_drop_column('dorm_building',   'version');
CALL campus_drop_column('dorm_room',       'update_time');
CALL campus_drop_column('dorm_room',       'create_by');
CALL campus_drop_column('dorm_room',       'update_by');
CALL campus_drop_column('dorm_room',       'version');
CALL campus_drop_column('dorm_assignment', 'update_time');
CALL campus_drop_column('dorm_assignment', 'create_by');
CALL campus_drop_column('dorm_assignment', 'update_by');
CALL campus_drop_column('dorm_assignment', 'version');
CALL campus_drop_column('fin_bill',        'update_time');
CALL campus_drop_column('fin_bill',        'create_by');
CALL campus_drop_column('fin_bill',        'update_by');
CALL campus_drop_column('fin_bill',        'version');

-- 逻辑删除列
CALL campus_drop_column('sys_user',        'deleted');
CALL campus_drop_column('sys_role',        'deleted');
CALL campus_drop_column('sys_menu',        'deleted');
CALL campus_drop_column('org_dept',        'deleted');
CALL campus_drop_column('org_major',       'deleted');
CALL campus_drop_column('org_class',       'deleted');
CALL campus_drop_column('stu_student',     'deleted');
CALL campus_drop_column('edu_course',      'deleted');
CALL campus_drop_column('edu_offering',    'deleted');
CALL campus_drop_column('hr_teacher',      'deleted');
CALL campus_drop_column('dorm_building',   'deleted');
CALL campus_drop_column('dorm_room',       'deleted');
CALL campus_drop_column('fin_bill',        'deleted');

DROP PROCEDURE IF EXISTS campus_drop_column;
