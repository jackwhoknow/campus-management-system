package com.campus.finance.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("fin_bill")
public class FinBill {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private String semester;
    private String feeType;
    private BigDecimal amount;
    private BigDecimal paidAmount;
    private Integer status;
    private LocalDate dueDate;
    private LocalDateTime createTime;
}
