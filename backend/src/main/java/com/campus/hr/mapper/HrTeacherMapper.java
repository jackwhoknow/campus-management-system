package com.campus.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.hr.entity.HrTeacher;
import com.campus.hr.vo.TeacherVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface HrTeacherMapper extends BaseMapper<HrTeacher> {

    @Select("""
            <script>
            SELECT t.*, d.name AS dept_name
            FROM hr_teacher t
            LEFT JOIN org_dept d ON d.id = t.dept_id
            <where>
              AND t.deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (t.teacher_no LIKE CONCAT('%', #{keyword}, '%') OR t.name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="deptId != null">AND t.dept_id = #{deptId}</if>
              <if test="title != null and title != ''">AND t.title = #{title}</if>
            </where>
            ORDER BY t.id
            </script>
            """)
    IPage<TeacherVO> selectPageVO(Page<TeacherVO> page,
                                  @Param("keyword") String keyword,
                                  @Param("deptId") Long deptId,
                                  @Param("title") String title);

    @Select("""
            SELECT t.*, d.name AS dept_name
            FROM hr_teacher t
            LEFT JOIN org_dept d ON d.id = t.dept_id
            WHERE t.id = #{id} AND t.deleted = 0
            """)
    TeacherVO selectDetail(@Param("id") Long id);

    @Select("""
            <script>
            SELECT t.id, t.teacher_no, t.name, t.dept_id, d.name AS dept_name
            FROM hr_teacher t LEFT JOIN org_dept d ON d.id = t.dept_id
            <where>
              AND t.deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (t.teacher_no LIKE CONCAT('%', #{keyword}, '%') OR t.name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY t.id LIMIT 20
            </script>
            """)
    List<TeacherVO> selectOptions(@Param("keyword") String keyword);
}
