package com.campus.finance.vo;

import com.campus.finance.entity.FinBill;
import lombok.Data;

@Data
public class BillVO extends FinBill {
    private String studentNo;
    private String studentName;
    private String className;
}
