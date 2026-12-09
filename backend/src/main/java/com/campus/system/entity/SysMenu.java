package com.campus.system.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@TableName("sys_menu")
public class SysMenu extends LogicEntity {

    private Long parentId;
    private String name;
    private String path;
    private String component;
    private String icon;
    /** 0 目录 1 菜单 2 按钮 */
    private Integer type;
    private String perms;
    private Integer sort;
    private Integer visible;

    @TableField(exist = false)
    private List<SysMenu> children = new ArrayList<>();
}
