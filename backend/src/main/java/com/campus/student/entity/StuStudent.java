package com.campus.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("stu_student")
public class StuStudent {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentNo;
    private String name;
    private String gender;
    private LocalDate birthday;
    private String phone;
    private String email;
    private Long deptId;
    private Long majorId;
    private Long classId;
    private Integer enrollYear;
    private Integer status;
    private String address;
    private LocalDateTime createTime;
}
