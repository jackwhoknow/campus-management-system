package com.campus.dorm.entity;

import com.campus.common.BaseEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

@Data
@TableName("dorm_assignment")
public class DormAssignment extends BaseEntity {

    private Long studentId;
    private Long roomId;
    private String bedNo;
    private LocalDate checkInDate;
    private Integer status;
}
