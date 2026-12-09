package com.campus.academic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.academic.entity.EduEnrollment;
import com.campus.academic.vo.EnrollmentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface EduEnrollmentMapper extends BaseMapper<EduEnrollment> {

    @Select("""
            <script>
            SELECT e.id, e.student_id, s.student_no, s.name AS student_name,
                   e.offering_id, c.code AS course_code, c.name AS course_name,
                   o.semester, t.name AS teacher_name, c.credit, e.score, e.status, e.create_time
            FROM edu_enrollment e
            LEFT JOIN stu_student s ON s.id = e.student_id
            LEFT JOIN edu_offering o ON o.id = e.offering_id
            LEFT JOIN edu_course c ON c.id = o.course_id
            LEFT JOIN hr_teacher t ON t.id = o.teacher_id
            <where>
              <if test="keyword != null and keyword != ''">
                AND (s.name LIKE CONCAT('%', #{keyword}, '%')
                     OR s.student_no LIKE CONCAT('%', #{keyword}, '%')
                     OR c.name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="offeringId != null">AND e.offering_id = #{offeringId}</if>
              <if test="semester != null and semester != ''">AND o.semester = #{semester}</if>
            </where>
            ORDER BY e.id DESC
            </script>
            """)
    IPage<EnrollmentVO> selectPageVO(Page<EnrollmentVO> page,
                                     @Param("keyword") String keyword,
                                     @Param("offeringId") Long offeringId,
                                     @Param("semester") String semester);

    @Select("SELECT COUNT(*) FROM edu_enrollment WHERE offering_id = #{offeringId} AND status = 1")
    Long countActiveByOffering(@Param("offeringId") Long offeringId);

    @Select("""
            <script>
            SELECT e.id, e.student_id, s.student_no, s.name AS student_name,
                   e.offering_id, c.code AS course_code, c.name AS course_name,
                   o.semester, t.name AS teacher_name, c.credit, e.score, e.status, e.create_time
            FROM edu_enrollment e
            LEFT JOIN stu_student s ON s.id = e.student_id
            LEFT JOIN edu_offering o ON o.id = e.offering_id
            LEFT JOIN edu_course c ON c.id = o.course_id
            LEFT JOIN hr_teacher t ON t.id = o.teacher_id
            WHERE e.student_id = #{studentId} AND e.status = 1
              <if test="semester != null and semester != ''">AND o.semester = #{semester}</if>
            ORDER BY o.semester, c.code, e.id
            </script>
            """)
    List<EnrollmentVO> selectByStudent(@Param("studentId") Long studentId,
                                       @Param("semester") String semester);

    @Select("SELECT COUNT(*) FROM edu_enrollment WHERE student_id = #{studentId} AND status = 1")
    Long countActiveByStudent(@Param("studentId") Long studentId);
}
