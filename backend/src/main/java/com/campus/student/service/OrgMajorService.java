package com.campus.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.student.entity.OrgClass;
import com.campus.student.entity.OrgMajor;
import com.campus.student.mapper.OrgClassMapper;
import com.campus.student.mapper.OrgMajorMapper;
import com.campus.student.vo.OrgMajorVO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrgMajorService extends ServiceImpl<OrgMajorMapper, OrgMajor> {

    private final OrgClassMapper classMapper;

    public OrgMajorService(OrgClassMapper classMapper) {
        this.classMapper = classMapper;
    }

    public PageResult<OrgMajorVO> page(long page, long size, String keyword, Long deptId) {
        IPage<OrgMajorVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, deptId);
        return PageResult.of(result);
    }

    public List<OrgMajorVO> listAll(Long deptId) {
        return baseMapper.selectAllVO(deptId);
    }

    public void delete(Long id) {
        Long classes = classMapper.selectCount(new LambdaQueryWrapper<OrgClass>().eq(OrgClass::getMajorId, id));
        if (classes != null && classes > 0) {
            throw new BizException("该专业下存在班级，请先删除班级");
        }
        removeById(id);
    }
}
