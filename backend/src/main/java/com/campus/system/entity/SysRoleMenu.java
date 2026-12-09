package com.campus.system.entity;

import com.campus.common.BaseEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("sys_role_menu")
public class SysRoleMenu extends BaseEntity {

    private Long roleId;
    private Long menuId;
}
