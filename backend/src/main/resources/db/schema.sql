-- =============================================================
-- 综合性大学校园管理系统 - 建表脚本
-- 适用：MySQL 8.0（utf8mb4）；同时兼容 demo 配置下的 H2 MySQL 模式
-- 说明：首次初始化请先创建数据库 campus，再执行本脚本
-- =============================================================

-- ---------- 系统权限 ----------
CREATE TABLE IF NOT EXISTS sys_user (

  id BIGINT NOT NULL AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  password VARCHAR(100) NOT NULL,
  real_name VARCHAR(50),
  phone VARCHAR(20),
  email VARCHAR(100),
  status TINYINT NOT NULL DEFAULT 1,
  token_version INT NOT NULL DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (username)
);

CREATE TABLE IF NOT EXISTS sys_role (

  id BIGINT NOT NULL AUTO_INCREMENT,
  code VARCHAR(50) NOT NULL,
  name VARCHAR(50) NOT NULL,
  remark VARCHAR(200),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (code)
);

CREATE TABLE IF NOT EXISTS sys_menu (

  id BIGINT NOT NULL AUTO_INCREMENT,
  parent_id BIGINT NOT NULL DEFAULT 0,
  name VARCHAR(50) NOT NULL,
  path VARCHAR(100),
  component VARCHAR(100),
  icon VARCHAR(50),
  type TINYINT NOT NULL DEFAULT 1,
  perms VARCHAR(100),
  sort INT NOT NULL DEFAULT 0,
  visible TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS sys_user_role (

  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (user_id, role_id)
);

CREATE TABLE IF NOT EXISTS sys_role_menu (

  id BIGINT NOT NULL AUTO_INCREMENT,
  role_id BIGINT NOT NULL,
  menu_id BIGINT NOT NULL,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (role_id, menu_id)
);

-- ---------- 学生与组织 ----------
CREATE TABLE IF NOT EXISTS org_dept (

  id BIGINT NOT NULL AUTO_INCREMENT,
  code VARCHAR(50) NOT NULL,
  name VARCHAR(100) NOT NULL,
  dean VARCHAR(50),
  phone VARCHAR(20),
  sort INT NOT NULL DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (code)
);

CREATE TABLE IF NOT EXISTS org_major (

  id BIGINT NOT NULL AUTO_INCREMENT,
  code VARCHAR(50) NOT NULL,
  name VARCHAR(100) NOT NULL,
  dept_id BIGINT NOT NULL,
  duration INT NOT NULL DEFAULT 4,
  degree VARCHAR(20),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (code)
);

CREATE TABLE IF NOT EXISTS org_class (

  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  major_id BIGINT NOT NULL,
  grade_year INT,
  counselor VARCHAR(50),
  sort INT NOT NULL DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (major_id, name)
);

CREATE TABLE IF NOT EXISTS stu_student (

  id BIGINT NOT NULL AUTO_INCREMENT,
  student_no VARCHAR(30) NOT NULL,
  name VARCHAR(50) NOT NULL,
  gender VARCHAR(10),
  birthday DATE,
  phone VARCHAR(20),
  email VARCHAR(100),
  dept_id BIGINT,
  major_id BIGINT,
  class_id BIGINT,
  enroll_year INT,
  status TINYINT NOT NULL DEFAULT 1,
  address VARCHAR(200),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (student_no)
);

-- ---------- 教务 ----------
CREATE TABLE IF NOT EXISTS edu_course (

  id BIGINT NOT NULL AUTO_INCREMENT,
  code VARCHAR(30) NOT NULL,
  name VARCHAR(100) NOT NULL,
  credit DECIMAL(4,1) NOT NULL DEFAULT 0,
  hours INT NOT NULL DEFAULT 0,
  course_type VARCHAR(20),
  dept_id BIGINT,
  remark VARCHAR(200),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (code)
);

CREATE TABLE IF NOT EXISTS edu_offering (

  id BIGINT NOT NULL AUTO_INCREMENT,
  course_id BIGINT NOT NULL,
  teacher_id BIGINT,
  semester VARCHAR(30) NOT NULL,
  class_time VARCHAR(100),
  location VARCHAR(100),
  capacity INT NOT NULL DEFAULT 50,
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS edu_enrollment (

  id BIGINT NOT NULL AUTO_INCREMENT,
  student_id BIGINT NOT NULL,
  offering_id BIGINT NOT NULL,
  score DECIMAL(5,1),
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (student_id, offering_id)
);

-- ---------- 人事 ----------
CREATE TABLE IF NOT EXISTS hr_teacher (

  id BIGINT NOT NULL AUTO_INCREMENT,
  teacher_no VARCHAR(30) NOT NULL,
  name VARCHAR(50) NOT NULL,
  gender VARCHAR(10),
  phone VARCHAR(20),
  email VARCHAR(100),
  dept_id BIGINT,
  title VARCHAR(50),
  degree VARCHAR(20),
  hire_date DATE,
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (teacher_no)
);

-- ---------- 宿舍 ----------
CREATE TABLE IF NOT EXISTS dorm_building (

  id BIGINT NOT NULL AUTO_INCREMENT,
  code VARCHAR(30) NOT NULL,
  name VARCHAR(50) NOT NULL,
  gender VARCHAR(10),
  floors INT NOT NULL DEFAULT 1,
  manager VARCHAR(50),
  phone VARCHAR(20),
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (code)
);

CREATE TABLE IF NOT EXISTS dorm_room (

  id BIGINT NOT NULL AUTO_INCREMENT,
  building_id BIGINT NOT NULL,
  room_no VARCHAR(30) NOT NULL,
  capacity INT NOT NULL DEFAULT 4,
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (building_id, room_no)
);

CREATE TABLE IF NOT EXISTS dorm_assignment (

  id BIGINT NOT NULL AUTO_INCREMENT,
  student_id BIGINT NOT NULL,
  room_id BIGINT NOT NULL,
  bed_no VARCHAR(10),
  check_in_date DATE,
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE (room_id, bed_no)
);

-- ---------- 财务 ----------
CREATE TABLE IF NOT EXISTS fin_bill (

  id BIGINT NOT NULL AUTO_INCREMENT,
  student_id BIGINT NOT NULL,
  semester VARCHAR(30) NOT NULL,
  fee_type VARCHAR(20) NOT NULL,
  amount DECIMAL(10,2) NOT NULL DEFAULT 0,
  paid_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1,
  due_date DATE,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  create_by BIGINT,
  update_by BIGINT,
  version INT NOT NULL DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
);

-- ---------- 索引（列表过滤与关联） ----------
CREATE INDEX idx_menu_parent ON sys_menu (parent_id);
CREATE INDEX idx_user_role_user ON sys_user_role (user_id);
CREATE INDEX idx_role_menu_role ON sys_role_menu (role_id);
CREATE INDEX idx_major_dept ON org_major (dept_id);
CREATE INDEX idx_class_major ON org_class (major_id);
CREATE INDEX idx_student_dept ON stu_student (dept_id);
CREATE INDEX idx_student_class ON stu_student (class_id);
CREATE INDEX idx_offering_course ON edu_offering (course_id);
CREATE INDEX idx_offering_teacher ON edu_offering (teacher_id);
CREATE INDEX idx_enrollment_offering ON edu_enrollment (offering_id);
CREATE INDEX idx_enrollment_student ON edu_enrollment (student_id);
CREATE INDEX idx_teacher_dept ON hr_teacher (dept_id);
CREATE INDEX idx_room_building ON dorm_room (building_id);
CREATE INDEX idx_assignment_room ON dorm_assignment (room_id);
CREATE INDEX idx_assignment_student ON dorm_assignment (student_id);
CREATE INDEX idx_bill_student ON fin_bill (student_id);
