package com.campus.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

@Data
@TableName("hr_teacher")
public class HrTeacher {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String teacherNo;
    private String name;
    private String gender;
    private String phone;
    private String email;
    private Long deptId;
    private String title;
    private String degree;
    private LocalDate hireDate;
    private Integer status;
}
