package com.campus.academic.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("edu_enrollment")
public class EduEnrollment {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private Long offeringId;
    private BigDecimal score;
    private Integer status;
    private LocalDateTime createTime;
}
