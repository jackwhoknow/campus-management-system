package com.campus.hr.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.hr.entity.HrTeacher;
import com.campus.hr.mapper.HrTeacherMapper;
import com.campus.hr.vo.TeacherVO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeacherService extends ServiceImpl<HrTeacherMapper, HrTeacher> {

    public PageResult<TeacherVO> page(long page, long size, String keyword, Long deptId) {
        IPage<TeacherVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, deptId);
        return PageResult.of(result);
    }

    public List<TeacherVO> options(String keyword) {
        return baseMapper.selectOptions(keyword);
    }

    public void create(HrTeacher teacher) {
        if (teacher.getStatus() == null) {
            teacher.setStatus(1);
        }
        save(teacher);
    }

    public void update(Long id, HrTeacher teacher) {
        HrTeacher existing = getById(id);
        if (existing == null) {
            throw new BizException("教师不存在");
        }
        teacher.setId(id);
        teacher.setVersion(existing.getVersion());
        updateById(teacher);
    }
}
