package com.campus.academic.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.academic.entity.EduEnrollment;
import com.campus.academic.entity.EduOffering;
import com.campus.academic.mapper.EduEnrollmentMapper;
import com.campus.academic.mapper.EduOfferingMapper;
import com.campus.academic.vo.OfferingVO;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OfferingService extends ServiceImpl<EduOfferingMapper, EduOffering> {

    private final EduEnrollmentMapper enrollmentMapper;

    public OfferingService(EduEnrollmentMapper enrollmentMapper) {
        this.enrollmentMapper = enrollmentMapper;
    }

    public PageResult<OfferingVO> page(long page, long size, String keyword, String semester) {
        IPage<OfferingVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, semester);
        return PageResult.of(result);
    }

    public List<OfferingVO> options(String keyword, String semester) {
        return baseMapper.selectOptions(keyword, semester);
    }

    public void create(EduOffering offering) {
        if (offering.getStatus() == null) {
            offering.setStatus(1);
        }
        save(offering);
    }

    public void update(Long id, EduOffering offering) {
        EduOffering existing = getById(id);
        if (existing == null) {
            throw new BizException("开课记录不存在");
        }
        offering.setId(id);
        offering.setVersion(existing.getVersion());
        updateById(offering);
    }

    public void delete(Long id) {
        Long enrolled = enrollmentMapper.selectCount(
                new LambdaQueryWrapper<EduEnrollment>().eq(EduEnrollment::getOfferingId, id));
        if (enrolled != null && enrolled > 0) {
            throw new BizException("该教学班已有选课记录，不能删除");
        }
        removeById(id);
    }
}
