package com.campus.academic.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.academic.dto.EnrollmentRequest;
import com.campus.academic.dto.ScoreBatchRequest;
import com.campus.academic.entity.EduEnrollment;
import com.campus.academic.entity.EduOffering;
import com.campus.academic.mapper.EduEnrollmentMapper;
import com.campus.academic.mapper.EduOfferingMapper;
import com.campus.academic.vo.EnrollmentVO;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.student.entity.StuStudent;
import com.campus.student.mapper.StuStudentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class EnrollmentService extends ServiceImpl<EduEnrollmentMapper, EduEnrollment> {

    private final EduOfferingMapper offeringMapper;
    private final StuStudentMapper studentMapper;

    public EnrollmentService(EduOfferingMapper offeringMapper, StuStudentMapper studentMapper) {
        this.offeringMapper = offeringMapper;
        this.studentMapper = studentMapper;
    }

    public PageResult<EnrollmentVO> page(long page, long size, String keyword,
                                         Long offeringId, String semester) {
        IPage<EnrollmentVO> result = baseMapper.selectPageVO(
                new Page<>(page, size), keyword, offeringId, semester);
        return PageResult.of(result);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void enroll(EnrollmentRequest request) {
        StuStudent student = studentMapper.selectById(request.getStudentId());
        if (student == null || student.getStatus() == null || student.getStatus() != 1) {
            throw new BizException("学生不存在或不在读");
        }
        EduOffering offering = offeringMapper.selectByIdForUpdate(request.getOfferingId());
        if (offering == null || offering.getStatus() == null || offering.getStatus() != 1) {
            throw new BizException("该教学班不存在或未开放选课");
        }
        Long exists = count(new LambdaQueryWrapper<EduEnrollment>()
                .eq(EduEnrollment::getStudentId, request.getStudentId())
                .eq(EduEnrollment::getOfferingId, request.getOfferingId()));
        if (exists != null && exists > 0) {
            throw new BizException("该学生已选过此课程");
        }
        Long selected = baseMapper.countActiveByOffering(request.getOfferingId());
        int capacity = offering.getCapacity() == null ? 0 : offering.getCapacity();
        if (selected != null && selected >= capacity) {
            throw new BizException("该教学班选课人数已满");
        }
        EduEnrollment enrollment = new EduEnrollment();
        enrollment.setStudentId(request.getStudentId());
        enrollment.setOfferingId(request.getOfferingId());
        enrollment.setStatus(1);
        save(enrollment);
    }

    public void updateScore(Long id, BigDecimal score) {
        EduEnrollment enrollment = getById(id);
        if (enrollment == null) {
            throw new BizException("选课记录不存在");
        }
        enrollment.setScore(score);
        if (!updateById(enrollment)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    @Transactional
    public void updateScores(List<ScoreBatchRequest.Item> items) {
        for (ScoreBatchRequest.Item item : items) {
            updateScore(item.getId(), item.getScore());
        }
    }

    public List<EnrollmentVO> transcript(Long studentId, String semester) {
        return baseMapper.selectByStudent(studentId, semester);
    }
}
