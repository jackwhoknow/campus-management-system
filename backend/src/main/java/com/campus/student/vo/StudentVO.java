package com.campus.student.vo;

import com.campus.student.entity.StuStudent;
import lombok.Data;

@Data
public class StudentVO extends StuStudent {
    private String deptName;
    private String majorName;
    private String className;
}
