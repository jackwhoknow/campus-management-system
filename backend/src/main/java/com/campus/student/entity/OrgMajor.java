package com.campus.student.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("org_major")
public class OrgMajor extends LogicEntity {

    private String code;
    private String name;
    private Long deptId;
    private Integer duration;
    private String degree;
}
