package com.campus.student.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("stu_student")
public class StuStudent extends LogicEntity {

    @NotBlank(message = "学号不能为空")
    @Size(max = 30, message = "学号长度不能超过 30")
    private String studentNo;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "姓名长度不能超过 50")
    private String name;

    @Size(max = 10, message = "性别长度不能超过 10")
    private String gender;

    private LocalDate birthday;

    @Size(max = 20, message = "手机号长度不能超过 20")
    private String phone;

    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过 100")
    private String email;

    private Long deptId;
    private Long majorId;
    private Long classId;
    private Integer enrollYear;
    private Integer status;

    @Size(max = 200, message = "地址长度不能超过 200")
    private String address;
}
