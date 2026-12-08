-- =============================================================
-- 综合性大学校园管理系统 - 初始化数据
-- 默认账号：admin / admin123（超级管理员）
--           jwadmin / admin123（教务管理员）
--           xgadmin / admin123（学工管理员）
-- 密码为 BCrypt 哈希，首次登录后请及时修改
-- =============================================================

-- ---------- 角色 ----------
INSERT INTO sys_role (id, code, name, remark) VALUES
(1, 'SUPER_ADMIN', '超级管理员', '拥有全部权限'),
(2, 'ACADEMIC_ADMIN', '教务管理员', '学生与教务相关权限'),
(3, 'STUDENT_AFFAIRS', '学工管理员', '学生、宿舍与财务相关权限');

-- ---------- 菜单与权限点 ----------
INSERT INTO sys_menu (id, parent_id, name, path, component, icon, type, perms, sort, visible) VALUES
(1, 0, '首页仪表盘', '/dashboard', 'dashboard/index', 'Odometer', 1, 'dashboard:view', 1, 1),
(2, 0, '系统管理', '/system', NULL, 'Setting', 0, NULL, 2, 1),
(21, 2, '用户管理', '/system/users', 'system/UserList', 'User', 1, 'system:user:list', 1, 1),
(22, 2, '角色管理', '/system/roles', 'system/RoleList', 'Avatar', 1, 'system:role:list', 2, 1),
(23, 2, '菜单管理', '/system/menus', 'system/MenuList', 'Menu', 1, 'system:menu:list', 3, 1),
(211, 21, '用户新增', NULL, NULL, NULL, 2, 'system:user:add', 1, 0),
(212, 21, '用户编辑', NULL, NULL, NULL, 2, 'system:user:edit', 2, 0),
(213, 21, '用户删除', NULL, NULL, NULL, 2, 'system:user:delete', 3, 0),
(221, 22, '角色新增', NULL, NULL, NULL, 2, 'system:role:add', 1, 0),
(222, 22, '角色编辑', NULL, NULL, NULL, 2, 'system:role:edit', 2, 0),
(223, 22, '角色删除', NULL, NULL, NULL, 2, 'system:role:delete', 3, 0),
(231, 23, '菜单新增', NULL, NULL, NULL, 2, 'system:menu:add', 1, 0),
(232, 23, '菜单编辑', NULL, NULL, NULL, 2, 'system:menu:edit', 2, 0),
(233, 23, '菜单删除', NULL, NULL, NULL, 2, 'system:menu:delete', 3, 0),

(3, 0, '学生管理', '/student', NULL, 'School', 0, NULL, 3, 1),
(31, 3, '学生档案', '/student/students', 'student/StudentList', 'UserFilled', 1, 'student:student:list', 1, 1),
(32, 3, '组织架构', '/student/org', 'student/OrgStructure', 'OfficeBuilding', 1, 'student:org:list', 2, 1),
(311, 31, '学生新增', NULL, NULL, NULL, 2, 'student:student:add', 1, 0),
(312, 31, '学生编辑', NULL, NULL, NULL, 2, 'student:student:edit', 2, 0),
(313, 31, '学生删除', NULL, NULL, NULL, 2, 'student:student:delete', 3, 0),
(321, 32, '组织新增', NULL, NULL, NULL, 2, 'student:org:add', 1, 0),
(322, 32, '组织编辑', NULL, NULL, NULL, 2, 'student:org:edit', 2, 0),
(323, 32, '组织删除', NULL, NULL, NULL, 2, 'student:org:delete', 3, 0),

(4, 0, '教务管理', '/academic', NULL, 'Reading', 0, NULL, 4, 1),
(41, 4, '课程管理', '/academic/courses', 'academic/CourseList', 'Collection', 1, 'academic:course:list', 1, 1),
(42, 4, '开课管理', '/academic/offerings', 'academic/OfferingList', 'Calendar', 1, 'academic:offering:list', 2, 1),
(43, 4, '选课管理', '/academic/enrollments', 'academic/EnrollmentList', 'Tickets', 1, 'academic:enrollment:list', 3, 1),
(44, 4, '成绩管理', '/academic/grades', 'academic/GradeList', 'Document', 1, 'academic:grade:list', 4, 1),
(411, 41, '课程新增', NULL, NULL, NULL, 2, 'academic:course:add', 1, 0),
(412, 41, '课程编辑', NULL, NULL, NULL, 2, 'academic:course:edit', 2, 0),
(413, 41, '课程删除', NULL, NULL, NULL, 2, 'academic:course:delete', 3, 0),
(421, 42, '开课新增', NULL, NULL, NULL, 2, 'academic:offering:add', 1, 0),
(422, 42, '开课编辑', NULL, NULL, NULL, 2, 'academic:offering:edit', 2, 0),
(423, 42, '开课删除', NULL, NULL, NULL, 2, 'academic:offering:delete', 3, 0),
(431, 43, '学生选课', NULL, NULL, NULL, 2, 'academic:enrollment:add', 1, 0),
(432, 43, '退课', NULL, NULL, NULL, 2, 'academic:enrollment:delete', 2, 0),
(441, 44, '成绩录入', NULL, NULL, NULL, 2, 'academic:grade:edit', 1, 0),

(5, 0, '人事管理', '/hr', NULL, 'Postcard', 0, NULL, 5, 1),
(51, 5, '教师档案', '/hr/teachers', 'hr/TeacherList', 'Avatar', 1, 'hr:teacher:list', 1, 1),
(511, 51, '教师新增', NULL, NULL, NULL, 2, 'hr:teacher:add', 1, 0),
(512, 51, '教师编辑', NULL, NULL, NULL, 2, 'hr:teacher:edit', 2, 0),
(513, 51, '教师删除', NULL, NULL, NULL, 2, 'hr:teacher:delete', 3, 0),

(6, 0, '宿舍管理', '/dorm', NULL, 'House', 0, NULL, 6, 1),
(61, 6, '宿舍管理', '/dorm/rooms', 'dorm/DormManage', 'House', 1, 'dorm:view', 1, 1),
(611, 61, '楼栋新增', NULL, NULL, NULL, 2, 'dorm:building:add', 1, 0),
(612, 61, '楼栋编辑', NULL, NULL, NULL, 2, 'dorm:building:edit', 2, 0),
(613, 61, '楼栋删除', NULL, NULL, NULL, 2, 'dorm:building:delete', 3, 0),
(614, 61, '房间新增', NULL, NULL, NULL, 2, 'dorm:room:add', 4, 0),
(615, 61, '房间编辑', NULL, NULL, NULL, 2, 'dorm:room:edit', 5, 0),
(616, 61, '房间删除', NULL, NULL, NULL, 2, 'dorm:room:delete', 6, 0),
(617, 61, '住宿新增', NULL, NULL, NULL, 2, 'dorm:assignment:add', 7, 0),
(618, 61, '住宿编辑', NULL, NULL, NULL, 2, 'dorm:assignment:edit', 8, 0),
(619, 61, '住宿删除', NULL, NULL, NULL, 2, 'dorm:assignment:delete', 9, 0),

(7, 0, '财务学费', '/finance', NULL, 'Money', 0, NULL, 7, 1),
(71, 7, '学费账单', '/finance/bills', 'finance/BillList', 'Document', 1, 'finance:bill:list', 1, 1),
(711, 71, '账单新增', NULL, NULL, NULL, 2, 'finance:bill:add', 1, 0),
(712, 71, '账单编辑', NULL, NULL, NULL, 2, 'finance:bill:edit', 2, 0),
(713, 71, '账单删除', NULL, NULL, NULL, 2, 'finance:bill:delete', 3, 0);

-- ---------- 用户 ----------
INSERT INTO sys_user (id, username, password, real_name, phone, email, status) VALUES
(1, 'admin', '$2b$10$OJOtj/YbVEJQ3m2i..4YkepF7VOBgrSmWzuR01Ird3xzr6CYzkeWO', '系统管理员', '13800000001', 'admin@campus.edu', 1),
(2, 'jwadmin', '$2b$10$OJOtj/YbVEJQ3m2i..4YkepF7VOBgrSmWzuR01Ird3xzr6CYzkeWO', '教务管理员', '13800000002', 'jw@campus.edu', 1),
(3, 'xgadmin', '$2b$10$OJOtj/YbVEJQ3m2i..4YkepF7VOBgrSmWzuR01Ird3xzr6CYzkeWO', '学工管理员', '13800000003', 'xg@campus.edu', 1);

INSERT INTO sys_user_role (user_id, role_id) VALUES (1, 1), (2, 2), (3, 3);

-- 超级管理员：全部菜单
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1, id FROM sys_menu;
-- 教务管理员：仪表盘 + 学生 + 教务 + 人事
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 2, id FROM sys_menu
WHERE perms LIKE 'dashboard:%' OR perms LIKE 'student:%' OR perms LIKE 'academic:%' OR perms LIKE 'hr:%'
   OR (perms IS NULL AND id IN (3, 4, 5));
-- 学工管理员：仪表盘 + 学生 + 宿舍 + 财务
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 3, id FROM sys_menu
WHERE perms LIKE 'dashboard:%' OR perms LIKE 'student:%' OR perms LIKE 'dorm:%' OR perms LIKE 'finance:%'
   OR (perms IS NULL AND id IN (3, 6, 7));

-- ---------- 院系 / 专业 / 班级 ----------
INSERT INTO org_dept (id, code, name, dean, phone, sort) VALUES
(1, 'CS', '计算机学院', '王明', '010-60010001', 1),
(2, 'EM', '经济管理学院', '李华', '010-60010002', 2),
(3, 'FL', '外国语学院', '张丽', '010-60010003', 3),
(4, 'ME', '机械工程学院', '赵强', '010-60010004', 4);

INSERT INTO org_major (id, code, name, dept_id, duration, degree) VALUES
(1, 'SE', '软件工程', 1, 4, '工学'),
(2, 'CS', '计算机科学与技术', 1, 4, '工学'),
(3, 'ACC', '会计学', 2, 4, '管理学'),
(4, 'ENG', '英语', 3, 4, '文学'),
(5, 'MEE', '机械设计制造及其自动化', 4, 4, '工学'),
(6, 'IET', '国际经济与贸易', 2, 4, '经济学');

INSERT INTO org_class (id, name, major_id, grade_year, counselor, sort) VALUES
(1, '软工2301', 1, 2023, '陈晨', 1),
(2, '计科2301', 2, 2023, '刘洋', 2),
(3, '会计2301', 3, 2023, '周敏', 3),
(4, '英语2301', 4, 2023, '吴倩', 4),
(5, '机械2301', 5, 2023, '郑伟', 5),
(6, '国贸2301', 6, 2023, '孙浩', 6);

-- ---------- 学生 ----------
INSERT INTO stu_student (id, student_no, name, gender, birthday, phone, email, dept_id, major_id, class_id, enroll_year, status, address) VALUES
(1, '20230001', '李雷', '男', '2005-03-12', '13811110001', 'lilei@stu.campus.edu', 1, 1, 1, 2023, 1, '北京市海淀区'),
(2, '20230002', '韩梅梅', '女', '2005-07-08', '13811110002', 'hanmm@stu.campus.edu', 1, 1, 1, 2023, 1, '北京市朝阳区'),
(3, '20230003', '张伟', '男', '2004-11-21', '13811110003', 'zhangwei@stu.campus.edu', 1, 2, 2, 2023, 1, '河北省石家庄市'),
(4, '20230004', '王芳', '女', '2005-01-30', '13811110004', 'wangfang@stu.campus.edu', 1, 2, 2, 2023, 1, '山东省济南市'),
(5, '20230005', '刘洋', '男', '2004-09-15', '13811110005', 'liuyang@stu.campus.edu', 2, 3, 3, 2023, 1, '河南省郑州市'),
(6, '20230006', '陈静', '女', '2005-05-06', '13811110006', 'chenjing@stu.campus.edu', 3, 4, 4, 2023, 1, '江苏省南京市'),
(7, '20230007', '杨帆', '男', '2004-12-19', '13811110007', 'yangfan@stu.campus.edu', 4, 5, 5, 2023, 2, '四川省成都市'),
(8, '20230008', '赵敏', '女', '2005-02-14', '13811110008', 'zhaomin@stu.campus.edu', 2, 6, 6, 2023, 1, '浙江省杭州市');

-- ---------- 教师 ----------
INSERT INTO hr_teacher (id, teacher_no, name, gender, phone, email, dept_id, title, degree, hire_date, status) VALUES
(1, 'T2001', '王建国', '男', '13900000001', 'wangjg@campus.edu', 1, '教授', '博士', '2005-09-01', 1),
(2, 'T2002', '李晓红', '女', '13900000002', 'lixh@campus.edu', 1, '副教授', '硕士', '2010-09-01', 1),
(3, 'T2003', '张伟民', '男', '13900000003', 'zhangwm@campus.edu', 2, '教授', '博士', '2003-09-01', 1),
(4, 'T2004', '刘芳', '女', '13900000004', 'liufang@campus.edu', 3, '讲师', '硕士', '2015-09-01', 1),
(5, 'T2005', '陈志强', '男', '13900000005', 'chenzq@campus.edu', 4, '副教授', '博士', '2012-09-01', 1),
(6, 'T2006', '赵丽', '女', '13900000006', 'zhaoli@campus.edu', 2, '讲师', '硕士', '2018-09-01', 1);

-- ---------- 课程 / 开课 ----------
INSERT INTO edu_course (id, code, name, credit, hours, course_type, dept_id, remark) VALUES
(1, 'CS101', '程序设计基础', 4.0, 64, '必修', 1, '面向大一新生的编程入门课程'),
(2, 'CS201', '数据结构', 4.0, 64, '必修', 1, '核心专业基础课'),
(3, 'CS301', '数据库原理', 3.0, 48, '必修', 1, '关系数据库理论与应用'),
(4, 'EM101', '微观经济学', 3.0, 48, '必修', 2, NULL),
(5, 'EM201', '财务管理', 3.0, 48, '选修', 2, NULL),
(6, 'FL101', '大学英语', 3.5, 56, '必修', 3, NULL),
(7, 'ME101', '机械制图', 3.0, 48, '必修', 4, NULL),
(8, 'GE101', '中国近现代史纲要', 2.0, 32, '通识', 3, NULL);

INSERT INTO edu_offering (id, course_id, teacher_id, semester, class_time, location, capacity, status) VALUES
(1, 1, 1, '2026-2027-1', '周一 1-2 节', '教1-101', 60, 1),
(2, 2, 2, '2026-2027-1', '周二 3-4 节', '教1-203', 60, 1),
(3, 3, 2, '2026-2027-1', '周三 5-6 节', '实验楼-302', 50, 1),
(4, 4, 3, '2026-2027-1', '周一 3-4 节', '教2-101', 80, 1),
(5, 5, 6, '2026-2027-1', '周四 1-2 节', '教2-205', 60, 1),
(6, 6, 4, '2026-2027-1', '周二 1-2 节', '外语楼-101', 100, 1),
(7, 7, 5, '2026-2027-1', '周五 3-4 节', '机械楼-101', 50, 1),
(8, 8, 4, '2026-2027-1', '周四 5-6 节', '教3-301', 120, 1);

-- ---------- 选课与成绩 ----------
INSERT INTO edu_enrollment (id, student_id, offering_id, score, status) VALUES
(1, 1, 1, 88.0, 1),
(2, 2, 1, 92.0, 1),
(3, 3, 2, 85.5, 1),
(4, 1, 2, NULL, 1),
(5, 4, 4, 78.0, 1),
(6, 5, 4, 81.0, 1),
(7, 6, 6, 90.0, 1),
(8, 7, 7, NULL, 1),
(9, 8, 5, 76.5, 1),
(10, 3, 3, 83.0, 1);

-- ---------- 宿舍 ----------
INSERT INTO dorm_building (id, code, name, gender, floors, manager, phone) VALUES
(1, 'D1', '1号楼', '男', 6, '张师傅', '13700000001'),
(2, 'D2', '2号楼', '女', 6, '李阿姨', '13700000002');

INSERT INTO dorm_room (id, building_id, room_no, capacity, status) VALUES
(1, 1, '101', 4, 1),
(2, 1, '102', 4, 1),
(3, 1, '201', 4, 1),
(4, 2, '101', 4, 1),
(5, 2, '102', 4, 1),
(6, 2, '201', 4, 1),
(7, 1, '103', 4, 0),
(8, 2, '202', 4, 1);

INSERT INTO dorm_assignment (id, student_id, room_id, bed_no, check_in_date, status) VALUES
(1, 1, 1, '1', '2023-09-01', 1),
(2, 3, 1, '2', '2023-09-01', 1),
(3, 2, 4, '1', '2023-09-01', 1),
(4, 4, 2, '1', '2023-09-01', 1),
(5, 7, 3, '1', '2023-09-01', 1),
(6, 6, 5, '1', '2023-09-01', 1);

-- ---------- 学费账单 ----------
INSERT INTO fin_bill (id, student_id, semester, fee_type, amount, paid_amount, status, due_date) VALUES
(1, 1, '2026-2027-1', '学费', 5800.00, 5800.00, 3, '2026-09-30'),
(2, 1, '2026-2027-1', '住宿费', 1200.00, 1200.00, 3, '2026-09-30'),
(3, 2, '2026-2027-1', '学费', 5800.00, 0.00, 1, '2026-09-30'),
(4, 2, '2026-2027-1', '住宿费', 1200.00, 1200.00, 3, '2026-09-30'),
(5, 3, '2026-2027-1', '学费', 5200.00, 2000.00, 2, '2026-09-30'),
(6, 4, '2026-2027-1', '学费', 5200.00, 0.00, 1, '2026-09-30'),
(7, 5, '2026-2027-1', '学费', 4800.00, 4800.00, 3, '2026-09-30'),
(8, 6, '2026-2027-1', '学费', 4800.00, 0.00, 1, '2026-09-30');
