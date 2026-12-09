package com.campus.dorm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dorm.entity.DormAssignment;
import com.campus.dorm.vo.AssignmentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DormAssignmentMapper extends BaseMapper<DormAssignment> {

    @Select("""
            <script>
            SELECT a.*, s.student_no, s.name AS student_name,
                   r.building_id, b.name AS building_name, r.room_no
            FROM dorm_assignment a
            LEFT JOIN stu_student s ON s.id = a.student_id
            LEFT JOIN dorm_room r ON r.id = a.room_id
            LEFT JOIN dorm_building b ON b.id = r.building_id
            <where>
              <if test="keyword != null and keyword != ''">
                AND (s.name LIKE CONCAT('%', #{keyword}, '%')
                     OR s.student_no LIKE CONCAT('%', #{keyword}, '%')
                     OR r.room_no LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="buildingId != null">AND r.building_id = #{buildingId}</if>
            </where>
            ORDER BY a.id DESC
            </script>
            """)
    IPage<AssignmentVO> selectPageVO(Page<AssignmentVO> page,
                                     @Param("keyword") String keyword,
                                     @Param("buildingId") Long buildingId);
}
