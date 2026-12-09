package com.campus.academic.entity;

import com.campus.common.BaseEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("edu_enrollment")
public class EduEnrollment extends BaseEntity {

    private Long studentId;
    private Long offeringId;
    private BigDecimal score;
    private Integer status;
}
