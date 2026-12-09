package com.campus.student.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("org_dept")
public class OrgDept extends LogicEntity {

    private String code;
    private String name;
    private String dean;
    private String phone;
    private Integer sort;
}
