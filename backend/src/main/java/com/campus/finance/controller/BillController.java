package com.campus.finance.controller;

import com.campus.common.PageResult;
import com.campus.common.R;
import com.campus.finance.entity.FinBill;
import com.campus.finance.service.BillService;
import com.campus.finance.vo.BillVO;
import com.campus.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/finance/bills")
public class BillController {

    private final BillService billService;

    public BillController(BillService billService) {
        this.billService = billService;
    }

    @GetMapping
    @RequirePermission("finance:view")
    public R<PageResult<BillVO>> page(@RequestParam(defaultValue = "1") long page,
                                      @RequestParam(defaultValue = "10") long size,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) Integer status,
                                      @RequestParam(required = false) String semester,
                                      @RequestParam(required = false) Long studentId,
                                      @RequestParam(required = false) String feeType) {
        return R.ok(billService.page(page, size, keyword, status, semester, studentId, feeType));
    }

    @PostMapping
    @RequirePermission("finance:bill:add")
    public R<Void> create(@RequestBody @Valid FinBill bill) {
        billService.create(bill);
        return R.ok();
    }

    @PutMapping("/{id}")
    @RequirePermission("finance:bill:edit")
    public R<Void> update(@PathVariable Long id, @RequestBody @Valid FinBill bill) {
        billService.update(id, bill);
        return R.ok();
    }

    @PostMapping("/{id}/payment")
    @RequirePermission("finance:bill:edit")
    public R<Void> payment(@PathVariable Long id, @RequestParam BigDecimal amount) {
        billService.pay(id, amount);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("finance:bill:delete")
    public R<Void> delete(@PathVariable Long id) {
        billService.removeById(id);
        return R.ok();
    }
}
