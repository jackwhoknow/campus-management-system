package com.campus.finance.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.finance.entity.FinBill;
import com.campus.finance.mapper.FinBillMapper;
import com.campus.finance.vo.BillVO;
import com.campus.student.mapper.StuStudentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

@Service
public class BillService extends ServiceImpl<FinBillMapper, FinBill> {

    private final StuStudentMapper studentMapper;

    public BillService(StuStudentMapper studentMapper) {
        this.studentMapper = studentMapper;
    }

    public PageResult<BillVO> page(long page, long size, String keyword, Integer status, String semester,
                                   Long studentId, String feeType) {
        IPage<BillVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, status, semester,
                studentId, feeType);
        return PageResult.of(result);
    }

    public void create(FinBill bill) {
        validate(bill);
        save(bill);
    }

    public void update(Long id, FinBill bill) {
        FinBill existing = getById(id);
        if (existing == null) {
            throw new BizException("账单不存在");
        }
        validate(bill);
        bill.setId(id);
        bill.setVersion(existing.getVersion());
        if (!updateById(bill)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    @Transactional
    public void pay(Long id, BigDecimal payAmount) {
        if (payAmount == null || payAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("缴费金额必须大于 0");
        }
        FinBill bill = getById(id);
        if (bill == null) {
            throw new BizException("账单不存在");
        }
        BigDecimal amount = bill.getAmount() == null ? BigDecimal.ZERO : bill.getAmount();
        BigDecimal paid = bill.getPaidAmount() == null ? BigDecimal.ZERO : bill.getPaidAmount();
        BigDecimal remaining = amount.subtract(paid);
        if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("该账单已结清");
        }
        if (payAmount.compareTo(remaining) > 0) {
            throw new BizException("缴费金额超过应缴余额");
        }
        if (baseMapper.payAtomic(id, payAmount) == 0) {
            FinBill latest = getById(id);
            if (latest == null) {
                throw new BizException("账单不存在");
            }
            BigDecimal latestAmount = latest.getAmount() == null ? BigDecimal.ZERO : latest.getAmount();
            BigDecimal latestPaid = latest.getPaidAmount() == null ? BigDecimal.ZERO : latest.getPaidAmount();
            if (latestPaid.compareTo(latestAmount) >= 0) {
                throw new BizException("该账单已结清");
            }
            throw new BizException(409, "账单已发生变化，请刷新后重试");
        }
    }

    private void validate(FinBill bill) {
        if (bill.getStudentId() == null) {
            throw new BizException("请选择学生");
        }
        if (studentMapper.selectById(bill.getStudentId()) == null) {
            throw new BizException("学生不存在");
        }
        if (!StringUtils.hasText(bill.getSemester())) {
            throw new BizException("学期不能为空");
        }
        if (!StringUtils.hasText(bill.getFeeType())) {
            throw new BizException("费用类型不能为空");
        }
        BigDecimal amount = bill.getAmount() == null ? BigDecimal.ZERO : bill.getAmount();
        BigDecimal paid = bill.getPaidAmount() == null ? BigDecimal.ZERO : bill.getPaidAmount();
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("应缴金额不能为负数");
        }
        if (paid.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("已缴金额不能为负数");
        }
        if (paid.compareTo(amount) > 0) {
            throw new BizException("已缴金额不能超过应缴金额");
        }
        bill.setSemester(bill.getSemester().trim());
        bill.setFeeType(bill.getFeeType().trim());
        bill.setAmount(amount);
        bill.setPaidAmount(paid);
        bill.setStatus(resolveStatus(amount, paid));
    }

    private Integer resolveStatus(BigDecimal amount, BigDecimal paid) {
        if (paid.compareTo(BigDecimal.ZERO) <= 0) {
            return 1;
        }
        if (paid.compareTo(amount) >= 0) {
            return 3;
        }
        return 2;
    }
}
