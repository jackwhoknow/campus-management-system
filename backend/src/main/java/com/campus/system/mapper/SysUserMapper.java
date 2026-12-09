package com.campus.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.SysUser;
import com.campus.system.vo.UserRoleRef;
import com.campus.system.vo.UserVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("SELECT * FROM sys_user WHERE username = #{username} AND deleted = 0 LIMIT 1")
    SysUser selectByUsername(@Param("username") String username);

    @Select("""
            <script>
            SELECT u.id, u.username, u.real_name, u.phone, u.email, u.status, u.create_time
            FROM sys_user u
            <where>
              AND u.deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (u.username LIKE CONCAT('%', #{keyword}, '%')
                     OR u.real_name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY u.id
            </script>
            """)
    IPage<UserVO> selectPageVO(Page<UserVO> page, @Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT ur.user_id, r.id AS role_id, r.name AS role_name
            FROM sys_user_role ur
            JOIN sys_role r ON r.id = ur.role_id AND r.deleted = 0
            WHERE ur.user_id IN
            <foreach collection="userIds" item="uid" open="(" separator="," close=")">#{uid}</foreach>
            </script>
            """)
    List<UserRoleRef> selectUserRoles(@Param("userIds") List<Long> userIds);

    @Update("UPDATE sys_user SET token_version = token_version + 1 WHERE id = #{id} AND deleted = 0")
    int incrementTokenVersion(@Param("id") Long id);
}
