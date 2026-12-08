package com.campus.hr.vo;

import com.campus.hr.entity.HrTeacher;
import lombok.Data;

@Data
public class TeacherVO extends HrTeacher {
    private String deptName;
}
