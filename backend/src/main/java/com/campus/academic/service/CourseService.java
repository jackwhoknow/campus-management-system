package com.campus.academic.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.academic.entity.EduCourse;
import com.campus.academic.entity.EduOffering;
import com.campus.academic.mapper.EduCourseMapper;
import com.campus.academic.mapper.EduOfferingMapper;
import com.campus.academic.vo.CourseVO;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CourseService extends ServiceImpl<EduCourseMapper, EduCourse> {

    private final EduOfferingMapper offeringMapper;

    public CourseService(EduOfferingMapper offeringMapper) {
        this.offeringMapper = offeringMapper;
    }

    public PageResult<CourseVO> page(long page, long size, String keyword, Long deptId) {
        IPage<CourseVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, deptId);
        return PageResult.of(result);
    }

    public List<EduCourse> options(String keyword) {
        return baseMapper.selectOptions(keyword);
    }

    public void create(EduCourse course) {
        save(course);
    }

    public void update(Long id, EduCourse course) {
        EduCourse existing = getById(id);
        if (existing == null) {
            throw new BizException("课程不存在");
        }
        course.setId(id);
        course.setVersion(existing.getVersion());
        updateById(course);
    }

    public void delete(Long id) {
        Long offerings = offeringMapper.selectCount(
                new LambdaQueryWrapper<EduOffering>().eq(EduOffering::getCourseId, id));
        if (offerings != null && offerings > 0) {
            throw new BizException("该课程已有开课记录，不能删除");
        }
        removeById(id);
    }
}
