package com.campus.student.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.student.entity.StuStudent;
import com.campus.student.mapper.StuStudentMapper;
import com.campus.student.vo.StudentOption;
import com.campus.student.vo.StudentVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class StudentService extends ServiceImpl<StuStudentMapper, StuStudent> {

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

    private void validate(StuStudent student) {
        if (!StringUtils.hasText(student.getStudentNo())) {
            throw new BizException("学号不能为空");
        }
        if (!StringUtils.hasText(student.getName())) {
            throw new BizException("姓名不能为空");
        }
    }
}
