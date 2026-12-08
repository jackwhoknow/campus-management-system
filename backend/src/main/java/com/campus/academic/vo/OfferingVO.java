package com.campus.academic.vo;

import com.campus.academic.entity.EduOffering;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OfferingVO extends EduOffering {
    private String courseName;
    private String courseCode;
    private BigDecimal credit;
    private String teacherName;
    private Long selectedCount;
}
