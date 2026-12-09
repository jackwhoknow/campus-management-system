-- =============================================================
-- T1 增量迁移：审计字段、逻辑删除、乐观锁
-- 适用：已存在的 campus 数据库（MySQL 8.0+）
-- 特性：可重复执行；只补缺失列，不改已有数据
-- 回滚：U20261209_01__rollback_audit_logic_version.sql
-- =============================================================
SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS campus_add_column;
DELIMITER //
CREATE PROCEDURE campus_add_column(
    IN p_table VARCHAR(64),
    IN p_column VARCHAR(64),
    IN p_definition VARCHAR(255)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND COLUMN_NAME = p_column
    ) THEN
        SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN `', p_column, '` ', p_definition);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END //
DELIMITER ;

-- 全部业务表：审计字段 + version
CALL campus_add_column('sys_user',        'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('sys_user',        'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('sys_user',        'create_by',   'BIGINT NULL');
CALL campus_add_column('sys_user',        'update_by',   'BIGINT NULL');
CALL campus_add_column('sys_user',        'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('sys_role',        'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('sys_role',        'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('sys_role',        'create_by',   'BIGINT NULL');
CALL campus_add_column('sys_role',        'update_by',   'BIGINT NULL');
CALL campus_add_column('sys_role',        'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('sys_menu',        'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('sys_menu',        'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('sys_menu',        'create_by',   'BIGINT NULL');
CALL campus_add_column('sys_menu',        'update_by',   'BIGINT NULL');
CALL campus_add_column('sys_menu',        'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('sys_user_role',   'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('sys_user_role',   'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('sys_user_role',   'create_by',   'BIGINT NULL');
CALL campus_add_column('sys_user_role',   'update_by',   'BIGINT NULL');
CALL campus_add_column('sys_user_role',   'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('sys_role_menu',   'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('sys_role_menu',   'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('sys_role_menu',   'create_by',   'BIGINT NULL');
CALL campus_add_column('sys_role_menu',   'update_by',   'BIGINT NULL');
CALL campus_add_column('sys_role_menu',   'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('org_dept',        'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('org_dept',        'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('org_dept',        'create_by',   'BIGINT NULL');
CALL campus_add_column('org_dept',        'update_by',   'BIGINT NULL');
CALL campus_add_column('org_dept',        'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('org_major',       'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('org_major',       'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('org_major',       'create_by',   'BIGINT NULL');
CALL campus_add_column('org_major',       'update_by',   'BIGINT NULL');
CALL campus_add_column('org_major',       'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('org_class',       'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('org_class',       'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('org_class',       'create_by',   'BIGINT NULL');
CALL campus_add_column('org_class',       'update_by',   'BIGINT NULL');
CALL campus_add_column('org_class',       'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('stu_student',     'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('stu_student',     'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('stu_student',     'create_by',   'BIGINT NULL');
CALL campus_add_column('stu_student',     'update_by',   'BIGINT NULL');
CALL campus_add_column('stu_student',     'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('edu_course',      'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('edu_course',      'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('edu_course',      'create_by',   'BIGINT NULL');
CALL campus_add_column('edu_course',      'update_by',   'BIGINT NULL');
CALL campus_add_column('edu_course',      'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('edu_offering',    'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('edu_offering',    'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('edu_offering',    'create_by',   'BIGINT NULL');
CALL campus_add_column('edu_offering',    'update_by',   'BIGINT NULL');
CALL campus_add_column('edu_offering',    'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('edu_enrollment',  'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('edu_enrollment',  'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('edu_enrollment',  'create_by',   'BIGINT NULL');
CALL campus_add_column('edu_enrollment',  'update_by',   'BIGINT NULL');
CALL campus_add_column('edu_enrollment',  'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('hr_teacher',      'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('hr_teacher',      'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('hr_teacher',      'create_by',   'BIGINT NULL');
CALL campus_add_column('hr_teacher',      'update_by',   'BIGINT NULL');
CALL campus_add_column('hr_teacher',      'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('dorm_building',   'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('dorm_building',   'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('dorm_building',   'create_by',   'BIGINT NULL');
CALL campus_add_column('dorm_building',   'update_by',   'BIGINT NULL');
CALL campus_add_column('dorm_building',   'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('dorm_room',       'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('dorm_room',       'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('dorm_room',       'create_by',   'BIGINT NULL');
CALL campus_add_column('dorm_room',       'update_by',   'BIGINT NULL');
CALL campus_add_column('dorm_room',       'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('dorm_assignment', 'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('dorm_assignment', 'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('dorm_assignment', 'create_by',   'BIGINT NULL');
CALL campus_add_column('dorm_assignment', 'update_by',   'BIGINT NULL');
CALL campus_add_column('dorm_assignment', 'version',     'INT NOT NULL DEFAULT 0');

CALL campus_add_column('fin_bill',        'create_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('fin_bill',        'update_time', 'DATETIME DEFAULT CURRENT_TIMESTAMP');
CALL campus_add_column('fin_bill',        'create_by',   'BIGINT NULL');
CALL campus_add_column('fin_bill',        'update_by',   'BIGINT NULL');
CALL campus_add_column('fin_bill',        'version',     'INT NOT NULL DEFAULT 0');

-- 核心主数据/资源/可保留历史的主表：逻辑删除标记
CALL campus_add_column('sys_user',        'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('sys_role',        'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('sys_menu',        'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('org_dept',        'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('org_major',       'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('org_class',       'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('stu_student',     'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('edu_course',      'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('edu_offering',    'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('hr_teacher',      'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('dorm_building',   'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('dorm_room',       'deleted', 'TINYINT NOT NULL DEFAULT 0');
CALL campus_add_column('fin_bill',        'deleted', 'TINYINT NOT NULL DEFAULT 0');

DROP PROCEDURE IF EXISTS campus_add_column;
