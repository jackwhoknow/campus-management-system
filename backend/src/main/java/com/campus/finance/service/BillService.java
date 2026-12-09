package com.campus.finance.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.finance.entity.FinBill;
import com.campus.finance.mapper.FinBillMapper;
import com.campus.finance.vo.BillVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class BillService extends ServiceImpl<FinBillMapper, FinBill> {

    public PageResult<BillVO> page(long page, long size, String keyword, Integer status, String semester) {
        IPage<BillVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, status, semester);
        return PageResult.of(result);
    }

    public void create(FinBill bill) {
        normalize(bill);
        save(bill);
    }

    public void update(Long id, FinBill bill) {
        FinBill existing = getById(id);
        if (existing == null) {
            throw new BizException("账单不存在");
        }
        normalize(bill);
        bill.setId(id);
        bill.setVersion(existing.getVersion());
        updateById(bill);
    }

    private void normalize(FinBill bill) {
        BigDecimal amount = bill.getAmount() == null ? BigDecimal.ZERO : bill.getAmount();
        BigDecimal paid = bill.getPaidAmount() == null ? BigDecimal.ZERO : bill.getPaidAmount();
        if (paid.compareTo(amount) > 0) {
            paid = amount;
        }
        bill.setAmount(amount);
        bill.setPaidAmount(paid);
        if (paid.compareTo(BigDecimal.ZERO) <= 0) {
            bill.setStatus(1);
        } else if (paid.compareTo(amount) >= 0) {
            bill.setStatus(3);
        } else {
            bill.setStatus(2);
        }
    }
}
