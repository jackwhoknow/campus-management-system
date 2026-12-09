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
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class OfferingService extends ServiceImpl<EduOfferingMapper, EduOffering> {

    private final EduEnrollmentMapper enrollmentMapper;

    public OfferingService(EduEnrollmentMapper enrollmentMapper) {
        this.enrollmentMapper = enrollmentMapper;
    }

    public PageResult<OfferingVO> page(long page, long size, String keyword,
                                       String semester, Long courseId, Long teacherId) {
        IPage<OfferingVO> result = baseMapper.selectPageVO(
                new Page<>(page, size), keyword, semester, courseId, teacherId);
        return PageResult.of(result);
    }

    public List<OfferingVO> options(String keyword, String semester) {
        return baseMapper.selectOptions(keyword, semester);
    }

    public void create(EduOffering offering) {
        validate(offering);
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
        validate(offering);
        Long selected = enrollmentMapper.countActiveByOffering(id);
        if (selected != null && offering.getCapacity() != null && offering.getCapacity() < selected) {
            throw new BizException("容量不能小于当前选课人数");
        }
        offering.setId(id);
        offering.setVersion(existing.getVersion());
        if (!updateById(offering)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态不合法");
        }
        EduOffering existing = getById(id);
        if (existing == null) {
            throw new BizException("开课记录不存在");
        }
        EduOffering offering = new EduOffering();
        offering.setId(id);
        offering.setVersion(existing.getVersion());
        offering.setStatus(status);
        if (!updateById(offering)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    private void validate(EduOffering offering) {
        if (offering.getCourseId() == null || offering.getCourseId() <= 0) {
            throw new BizException("请选择课程");
        }
        if (offering.getTeacherId() != null && offering.getTeacherId() <= 0) {
            throw new BizException("请选择教师");
        }
        if (!StringUtils.hasText(offering.getSemester())) {
            throw new BizException("请填写学期");
        }
        if (offering.getCapacity() == null) {
            offering.setCapacity(50);
        }
        if (offering.getCapacity() <= 0) {
            throw new BizException("容量必须大于 0");
        }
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
