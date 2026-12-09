package com.campus.academic.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class EnrollmentVO {
    private Long id;
    private Long studentId;
    private String studentNo;
    private String studentName;
    private Long offeringId;
    private String courseCode;
    private String courseName;
    private String semester;
    private String teacherName;
    private BigDecimal credit;
    private BigDecimal score;
    private Integer status;
    private LocalDateTime createTime;
}
