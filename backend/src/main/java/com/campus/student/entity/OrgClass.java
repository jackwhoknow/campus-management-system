package com.campus.student.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("org_class")
public class OrgClass extends LogicEntity {

    private String name;
    private Long majorId;
    private Integer gradeYear;
    private String counselor;
    private Integer sort;
}
