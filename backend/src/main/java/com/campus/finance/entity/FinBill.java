package com.campus.finance.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("fin_bill")
public class FinBill extends LogicEntity {

    private Long studentId;
    private String semester;
    private String feeType;
    private BigDecimal amount;
    private BigDecimal paidAmount;
    private Integer status;
    private LocalDate dueDate;
}
