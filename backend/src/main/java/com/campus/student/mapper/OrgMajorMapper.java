package com.campus.student.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.student.entity.OrgMajor;
import com.campus.student.vo.OrgMajorVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OrgMajorMapper extends BaseMapper<OrgMajor> {

    @Select("""
            <script>
            SELECT m.*, d.name AS dept_name
            FROM org_major m
            LEFT JOIN org_dept d ON d.id = m.dept_id
            <where>
              AND m.deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (m.name LIKE CONCAT('%', #{keyword}, '%') OR m.code LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="deptId != null">AND m.dept_id = #{deptId}</if>
            </where>
            ORDER BY m.id
            </script>
            """)
    IPage<OrgMajorVO> selectPageVO(Page<OrgMajorVO> page,
                                   @Param("keyword") String keyword,
                                   @Param("deptId") Long deptId);

    @Select("""
            <script>
            SELECT m.*, d.name AS dept_name
            FROM org_major m
            LEFT JOIN org_dept d ON d.id = m.dept_id
            <where>
              AND m.deleted = 0
              <if test="deptId != null">AND m.dept_id = #{deptId}</if>
            </where>
            ORDER BY m.id
            </script>
            """)
    List<OrgMajorVO> selectAllVO(@Param("deptId") Long deptId);
}
