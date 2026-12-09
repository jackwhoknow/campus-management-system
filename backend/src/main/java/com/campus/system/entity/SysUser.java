package com.campus.system.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("sys_user")
public class SysUser extends LogicEntity {

    private String username;
    private String password;
    private String realName;
    private String phone;
    private String email;
    private Integer status;
    private Integer tokenVersion;

    @TableField(exist = false)
    private List<Long> roleIds;
}
