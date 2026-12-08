package com.campus.academic.vo;

import com.campus.academic.entity.EduCourse;
import lombok.Data;

@Data
public class CourseVO extends EduCourse {
    private String deptName;
}
