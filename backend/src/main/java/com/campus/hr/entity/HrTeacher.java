package com.campus.hr.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
@TableName("hr_teacher")
public class HrTeacher extends LogicEntity {

    @NotBlank(message = "教师工号不能为空")
    @Size(max = 30, message = "教师工号长度不能超过 30")
    private String teacherNo;

    @NotBlank(message = "教师姓名不能为空")
    @Size(max = 50, message = "教师姓名长度不能超过 50")
    private String name;

    @Size(max = 10, message = "性别长度不能超过 10")
    private String gender;

    @Size(max = 20, message = "手机号长度不能超过 20")
    private String phone;

    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过 100")
    private String email;

    private Long deptId;

    @Size(max = 50, message = "职称长度不能超过 50")
    private String title;

    @Size(max = 20, message = "学历长度不能超过 20")
    private String degree;

    private LocalDate hireDate;
    private Integer status;
}
