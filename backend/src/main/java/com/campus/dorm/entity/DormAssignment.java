package com.campus.dorm.entity;

import com.campus.common.BaseEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
@TableName("dorm_assignment")
public class DormAssignment extends BaseEntity {

    private Long studentId;
    private Long roomId;

    @Size(max = 10, message = "床位号长度不能超过 10")
    private String bedNo;

    private LocalDate checkInDate;
    private Integer status;
}
