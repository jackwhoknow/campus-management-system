package com.campus.academic.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("edu_course")
public class EduCourse extends LogicEntity {

    private String code;
    private String name;
    private BigDecimal credit;
    private Integer hours;
    private String courseType;
    private Long deptId;
    private String remark;
}
