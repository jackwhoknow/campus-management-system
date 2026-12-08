package com.campus.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.student.entity.OrgClass;
import com.campus.student.entity.StuStudent;
import com.campus.student.mapper.OrgClassMapper;
import com.campus.student.mapper.StuStudentMapper;
import com.campus.student.vo.OrgClassVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class OrgClassService extends ServiceImpl<OrgClassMapper, OrgClass> {

    private final StuStudentMapper studentMapper;

    public OrgClassService(StuStudentMapper studentMapper) {
        this.studentMapper = studentMapper;
    }

    public PageResult<OrgClassVO> page(long page, long size, String keyword, Long majorId) {
        IPage<OrgClassVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, majorId);
        return PageResult.of(result);
    }

    public List<OrgClassVO> listAll(Long majorId) {
        return baseMapper.selectAllVO(majorId);
    }

    public void delete(Long id) {
        Long students = studentMapper.selectCount(new LambdaQueryWrapper<StuStudent>().eq(StuStudent::getClassId, id));
        if (students != null && students > 0) {
            throw new BizException("该班级下存在学生，请先调整学生班级");
        }
        removeById(id);
    }
}
