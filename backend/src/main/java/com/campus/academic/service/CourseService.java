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
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class CourseService extends ServiceImpl<EduCourseMapper, EduCourse> {

    private final EduOfferingMapper offeringMapper;

    public CourseService(EduOfferingMapper offeringMapper) {
        this.offeringMapper = offeringMapper;
    }

    public PageResult<CourseVO> page(long page, long size, String keyword,
                                     Long deptId, String courseType) {
        IPage<CourseVO> result = baseMapper.selectPageVO(
                new Page<>(page, size), keyword, deptId, courseType);
        return PageResult.of(result);
    }

    public List<EduCourse> options(String keyword) {
        return baseMapper.selectOptions(keyword);
    }

    public void create(EduCourse course) {
        validate(course);
        Long exists = lambdaQuery().eq(EduCourse::getCode, course.getCode()).count();
        if (exists != null && exists > 0) {
            throw new BizException("课程代码已存在");
        }
        save(course);
    }

    public void update(Long id, EduCourse course) {
        EduCourse existing = getById(id);
        if (existing == null) {
            throw new BizException("课程不存在");
        }
        validate(course);
        Long exists = lambdaQuery()
                .eq(EduCourse::getCode, course.getCode())
                .ne(EduCourse::getId, id)
                .count();
        if (exists != null && exists > 0) {
            throw new BizException("课程代码已存在");
        }
        course.setId(id);
        course.setVersion(existing.getVersion());
        if (!updateById(course)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    private void validate(EduCourse course) {
        if (!StringUtils.hasText(course.getCode())) {
            throw new BizException("课程代码不能为空");
        }
        if (!StringUtils.hasText(course.getName())) {
            throw new BizException("课程名称不能为空");
        }
        if (course.getCredit() != null && course.getCredit().signum() < 0) {
            throw new BizException("学分不能小于 0");
        }
        if (course.getHours() != null && course.getHours() < 0) {
            throw new BizException("学时不能小于 0");
        }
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
