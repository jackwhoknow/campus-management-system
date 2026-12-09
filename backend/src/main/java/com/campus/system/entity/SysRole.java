package com.campus.system.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("sys_role")
public class SysRole extends LogicEntity {

    private String code;
    private String name;
    private String remark;

    @TableField(exist = false)
    private List<Long> menuIds;
}
