package com.campus.finance.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("fin_bill")
public class FinBill extends LogicEntity {

    private Long studentId;

    @NotBlank(message = "学期不能为空")
    @Size(max = 30, message = "学期长度不能超过 30")
    private String semester;

    @NotBlank(message = "费用类型不能为空")
    @Size(max = 20, message = "费用类型长度不能超过 20")
    private String feeType;

    @DecimalMin(value = "0.00", message = "应缴金额不能为负数")
    @Digits(integer = 8, fraction = 2, message = "应缴金额最多 8 位整数、2 位小数")
    private BigDecimal amount;

    @DecimalMin(value = "0.00", message = "已缴金额不能为负数")
    @Digits(integer = 8, fraction = 2, message = "已缴金额最多 8 位整数、2 位小数")
    private BigDecimal paidAmount;

    private Integer status;
    private LocalDate dueDate;
}
