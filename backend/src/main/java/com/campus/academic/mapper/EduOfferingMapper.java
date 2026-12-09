package com.campus.academic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.academic.entity.EduOffering;
import com.campus.academic.vo.OfferingVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface EduOfferingMapper extends BaseMapper<EduOffering> {

    @Select("""
            <script>
            SELECT o.*, c.name AS course_name, c.code AS course_code, c.credit AS credit,
                   t.name AS teacher_name,
                   (SELECT COUNT(*) FROM edu_enrollment e
                     WHERE e.offering_id = o.id AND e.status = 1) AS selected_count
            FROM edu_offering o
            LEFT JOIN edu_course c ON c.id = o.course_id
            LEFT JOIN hr_teacher t ON t.id = o.teacher_id
            <where>
              AND o.deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (c.name LIKE CONCAT('%', #{keyword}, '%') OR c.code LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="semester != null and semester != ''">AND o.semester = #{semester}</if>
              <if test="courseId != null">AND o.course_id = #{courseId}</if>
              <if test="teacherId != null">AND o.teacher_id = #{teacherId}</if>
            </where>
            ORDER BY o.id DESC
            </script>
            """)
    IPage<OfferingVO> selectPageVO(Page<OfferingVO> page,
                                   @Param("keyword") String keyword,
                                   @Param("semester") String semester,
                                   @Param("courseId") Long courseId,
                                   @Param("teacherId") Long teacherId);

    @Select("""
            <script>
            SELECT o.id, c.name AS course_name, o.semester, t.name AS teacher_name,
                   o.capacity,
                   (SELECT COUNT(*) FROM edu_enrollment e
                     WHERE e.offering_id = o.id AND e.status = 1) AS selected_count
            FROM edu_offering o
            LEFT JOIN edu_course c ON c.id = o.course_id
            LEFT JOIN hr_teacher t ON t.id = o.teacher_id
            WHERE o.status = 1 AND o.deleted = 0
              <if test="semester != null and semester != ''">AND o.semester = #{semester}</if>
              <if test="keyword != null and keyword != ''">
                AND (c.name LIKE CONCAT('%', #{keyword}, '%') OR c.code LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            ORDER BY o.id DESC LIMIT 30
            </script>
            """)
    List<OfferingVO> selectOptions(@Param("keyword") String keyword,
                                   @Param("semester") String semester);

    @Select("SELECT * FROM edu_offering WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    EduOffering selectByIdForUpdate(@Param("id") Long id);
}
