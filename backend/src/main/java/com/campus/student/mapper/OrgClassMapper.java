package com.campus.student.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.student.entity.OrgClass;
import com.campus.student.vo.OrgClassVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OrgClassMapper extends BaseMapper<OrgClass> {

    @Select("""
            <script>
            SELECT c.*, m.name AS major_name, d.name AS dept_name
            FROM org_class c
            LEFT JOIN org_major m ON m.id = c.major_id
            LEFT JOIN org_dept d ON d.id = m.dept_id
            <where>
              AND c.deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (c.name LIKE CONCAT('%', #{keyword}, '%') OR c.counselor LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="majorId != null">AND c.major_id = #{majorId}</if>
            </where>
            ORDER BY c.id
            </script>
            """)
    IPage<OrgClassVO> selectPageVO(Page<OrgClassVO> page,
                                   @Param("keyword") String keyword,
                                   @Param("majorId") Long majorId);

    @Select("""
            <script>
            SELECT c.*, m.name AS major_name, d.name AS dept_name
            FROM org_class c
            LEFT JOIN org_major m ON m.id = c.major_id
            LEFT JOIN org_dept d ON d.id = m.dept_id
            <where>
              AND c.deleted = 0
              <if test="majorId != null">AND c.major_id = #{majorId}</if>
            </where>
            ORDER BY c.id
            </script>
            """)
    List<OrgClassVO> selectAllVO(@Param("majorId") Long majorId);
}
