package com.campus.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.student.entity.OrgDept;
import com.campus.student.entity.OrgMajor;
import com.campus.student.mapper.OrgDeptMapper;
import com.campus.student.mapper.OrgMajorMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class OrgDeptService extends ServiceImpl<OrgDeptMapper, OrgDept> {

    private final OrgMajorMapper majorMapper;

    public OrgDeptService(OrgMajorMapper majorMapper) {
        this.majorMapper = majorMapper;
    }

    public PageResult<OrgDept> page(long page, long size, String keyword) {
        LambdaQueryWrapper<OrgDept> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(OrgDept::getName, keyword).or().like(OrgDept::getCode, keyword));
        }
        wrapper.orderByAsc(OrgDept::getSort).orderByAsc(OrgDept::getId);
        IPage<OrgDept> result = page(new Page<>(page, size), wrapper);
        return PageResult.of(result);
    }

    public List<OrgDept> listAll() {
        return lambdaQuery().orderByAsc(OrgDept::getSort).orderByAsc(OrgDept::getId).list();
    }

    public void delete(Long id) {
        Long majors = majorMapper.selectCount(new LambdaQueryWrapper<OrgMajor>().eq(OrgMajor::getDeptId, id));
        if (majors != null && majors > 0) {
            throw new BizException("该院系下存在专业，请先删除专业");
        }
        removeById(id);
    }
}
