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

import java.util.List;

@Service
public class StudentService extends ServiceImpl<StuStudentMapper, StuStudent> {

    public PageResult<StudentVO> page(long page, long size, String keyword, Long deptId, Long classId) {
        IPage<StudentVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, deptId, classId);
        return PageResult.of(result);
    }

    public List<StudentOption> options(String keyword) {
        return baseMapper.selectOptions(keyword);
    }

    public void create(StuStudent student) {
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
        student.setId(id);
        student.setVersion(existing.getVersion());
        updateById(student);
    }
}
