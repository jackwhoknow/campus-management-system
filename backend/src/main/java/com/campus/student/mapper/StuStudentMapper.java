package com.campus.student.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.student.entity.StuStudent;
import com.campus.student.vo.StudentOption;
import com.campus.student.vo.StudentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface StuStudentMapper extends BaseMapper<StuStudent> {

    @Select("""
            <script>
            SELECT s.*, d.name AS dept_name, m.name AS major_name, c.name AS class_name
            FROM stu_student s
            LEFT JOIN org_dept d ON d.id = s.dept_id
            LEFT JOIN org_major m ON m.id = s.major_id
            LEFT JOIN org_class c ON c.id = s.class_id
            <where>
              AND s.deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (s.student_no LIKE CONCAT('%', #{keyword}, '%') OR s.name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="deptId != null">AND s.dept_id = #{deptId}</if>
              <if test="majorId != null">AND s.major_id = #{majorId}</if>
              <if test="classId != null">AND s.class_id = #{classId}</if>
            </where>
            ORDER BY s.id DESC
            </script>
            """)
    IPage<StudentVO> selectPageVO(Page<StudentVO> page,
                                  @Param("keyword") String keyword,
                                  @Param("deptId") Long deptId,
                                  @Param("majorId") Long majorId,
                                  @Param("classId") Long classId);

    @Select("""
            SELECT s.*, d.name AS dept_name, m.name AS major_name, c.name AS class_name
            FROM stu_student s
            LEFT JOIN org_dept d ON d.id = s.dept_id
            LEFT JOIN org_major m ON m.id = s.major_id
            LEFT JOIN org_class c ON c.id = s.class_id
            WHERE s.id = #{id} AND s.deleted = 0
            """)
    StudentVO selectDetail(@Param("id") Long id);

    @Select("""
            <script>
            SELECT id, student_no, name FROM stu_student
            <where>
              AND deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (student_no LIKE CONCAT('%', #{keyword}, '%') OR name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY id DESC LIMIT 20
            </script>
            """)
    List<StudentOption> selectOptions(@Param("keyword") String keyword);

    @Select("SELECT * FROM stu_student WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    StuStudent selectByIdForUpdate(@Param("id") Long id);
}
