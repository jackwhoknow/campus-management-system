package com.campus.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.system.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    @Select("""
            SELECT DISTINCT m.* FROM sys_menu m
            JOIN sys_role_menu rm ON rm.menu_id = m.id
            JOIN sys_user_role ur ON ur.role_id = rm.role_id
            WHERE ur.user_id = #{userId} AND m.type IN (0, 1) AND m.visible = 1 AND m.deleted = 0
            ORDER BY m.sort, m.id
            """)
    List<SysMenu> selectMenusByUserId(@Param("userId") Long userId);

    @Select("""
            SELECT DISTINCT m.perms FROM sys_menu m
            JOIN sys_role_menu rm ON rm.menu_id = m.id
            JOIN sys_user_role ur ON ur.role_id = rm.role_id
            WHERE ur.user_id = #{userId} AND m.perms IS NOT NULL AND m.perms <> '' AND m.deleted = 0
            """)
    List<String> selectPermsByUserId(@Param("userId") Long userId);
}
