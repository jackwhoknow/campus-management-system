package com.campus.academic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.academic.entity.EduCourse;
import com.campus.academic.vo.CourseVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface EduCourseMapper extends BaseMapper<EduCourse> {

    @Select("""
            <script>
            SELECT c.*, d.name AS dept_name
            FROM edu_course c
            LEFT JOIN org_dept d ON d.id = c.dept_id
            <where>
              AND c.deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (c.name LIKE CONCAT('%', #{keyword}, '%') OR c.code LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="deptId != null">AND c.dept_id = #{deptId}</if>
              <if test="courseType != null and courseType != ''">AND c.course_type = #{courseType}</if>
            </where>
            ORDER BY c.id
            </script>
            """)
    IPage<CourseVO> selectPageVO(Page<CourseVO> page,
                                 @Param("keyword") String keyword,
                                 @Param("deptId") Long deptId,
                                 @Param("courseType") String courseType);

    @Select("""
            <script>
            SELECT id, code, name, credit FROM edu_course
            <where>
              AND deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (name LIKE CONCAT('%', #{keyword}, '%') OR code LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY id LIMIT 20
            </script>
            """)
    List<EduCourse> selectOptions(@Param("keyword") String keyword);
}
