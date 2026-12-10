package com.campus.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.academic.entity.EduEnrollment;
import com.campus.academic.mapper.EduEnrollmentMapper;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.dorm.entity.DormAssignment;
import com.campus.dorm.mapper.DormAssignmentMapper;
import com.campus.finance.entity.FinBill;
import com.campus.finance.mapper.FinBillMapper;
import com.campus.student.entity.StuStudent;
import com.campus.student.mapper.StuStudentMapper;
import com.campus.student.vo.StudentOption;
import com.campus.student.vo.StudentVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class StudentService extends ServiceImpl<StuStudentMapper, StuStudent> {

    private final EduEnrollmentMapper enrollmentMapper;
    private final FinBillMapper billMapper;
    private final DormAssignmentMapper assignmentMapper;

    public StudentService(EduEnrollmentMapper enrollmentMapper, FinBillMapper billMapper,
                          DormAssignmentMapper assignmentMapper) {
        this.enrollmentMapper = enrollmentMapper;
        this.billMapper = billMapper;
        this.assignmentMapper = assignmentMapper;
    }

    public PageResult<StudentVO> page(long page, long size, String keyword,
                                      Long deptId, Long majorId, Long classId) {
        IPage<StudentVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, deptId, majorId, classId);
        return PageResult.of(result);
    }

    public StudentVO detail(Long id) {
        StudentVO vo = baseMapper.selectDetail(id);
        if (vo == null) {
            throw new BizException("学生不存在");
        }
        return vo;
    }

    public List<StudentOption> options(String keyword) {
        return baseMapper.selectOptions(keyword);
    }

    public void create(StuStudent student) {
        validate(student);
        Long exists = lambdaQuery().eq(StuStudent::getStudentNo, student.getStudentNo()).count();
        if (exists != null && exists > 0) {
            throw new BizException("学号已存在");
        }
        if (student.getStatus() == null) {
            student.setStatus(1);
        }
        save(student);
    }

    public void update(Long id, StuStudent student) {
        StuStudent existing = getById(id);
        if (existing == null) {
            throw new BizException("学生不存在");
        }
        validate(student);
        Long exists = lambdaQuery()
                .eq(StuStudent::getStudentNo, student.getStudentNo())
                .ne(StuStudent::getId, id)
                .count();
        if (exists != null && exists > 0) {
            throw new BizException("学号已存在");
        }
        student.setId(id);
        student.setVersion(existing.getVersion());
        if (!updateById(student)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    @Transactional
    public void delete(Long id) {
        if (getById(id) == null) {
            throw new BizException("学生不存在或已删除");
        }
        Long enrollments = enrollmentMapper.selectCount(
                new LambdaQueryWrapper<EduEnrollment>().eq(EduEnrollment::getStudentId, id));
        if (enrollments != null && enrollments > 0) {
            throw new BizException("该学生存在选课/成绩记录，请先删除选课记录");
        }
        Long bills = billMapper.selectCount(
                new LambdaQueryWrapper<FinBill>().eq(FinBill::getStudentId, id));
        if (bills != null && bills > 0) {
            throw new BizException("该学生存在学费账单，请先删除账单");
        }
        Long assignments = assignmentMapper.selectCount(
                new LambdaQueryWrapper<DormAssignment>().eq(DormAssignment::getStudentId, id));
        if (assignments != null && assignments > 0) {
            throw new BizException("该学生存在住宿记录（含历史退宿），请先删除住宿记录");
        }
        removeById(id);
    }

    private void validate(StuStudent student) {
        if (!StringUtils.hasText(student.getStudentNo())) {
            throw new BizException("学号不能为空");
        }
        if (!StringUtils.hasText(student.getName())) {
            throw new BizException("姓名不能为空");
        }
    }
}
