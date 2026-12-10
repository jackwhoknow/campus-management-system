package com.campus.academic.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("edu_course")
public class EduCourse extends LogicEntity {

    @NotBlank(message = "课程代码不能为空")
    @Size(max = 30, message = "课程代码长度不能超过 30")
    private String code;

    @NotBlank(message = "课程名称不能为空")
    @Size(max = 100, message = "课程名称长度不能超过 100")
    private String name;

    @DecimalMin(value = "0.0", message = "学分不能为负数")
    @Digits(integer = 3, fraction = 1, message = "学分最多 3 位整数、1 位小数")
    private BigDecimal credit;

    @Min(value = 0, message = "学时不能为负数")
    private Integer hours;

    @Size(max = 20, message = "课程类型长度不能超过 20")
    private String courseType;

    private Long deptId;

    @Size(max = 200, message = "备注长度不能超过 200")
    private String remark;
}
