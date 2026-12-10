package com.campus.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.academic.entity.EduOffering;
import com.campus.academic.mapper.EduOfferingMapper;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.hr.entity.HrTeacher;
import com.campus.hr.mapper.HrTeacherMapper;
import com.campus.hr.vo.TeacherVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class TeacherService extends ServiceImpl<HrTeacherMapper, HrTeacher> {

    private final EduOfferingMapper offeringMapper;

    public TeacherService(EduOfferingMapper offeringMapper) {
        this.offeringMapper = offeringMapper;
    }

    public PageResult<TeacherVO> page(long page, long size, String keyword, Long deptId, String title) {
        IPage<TeacherVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, deptId, title);
        return PageResult.of(result);
    }

    public List<TeacherVO> options(String keyword) {
        return baseMapper.selectOptions(keyword);
    }

    public TeacherVO detail(Long id) {
        TeacherVO teacher = baseMapper.selectDetail(id);
        if (teacher == null) {
            throw new BizException("教师不存在");
        }
        return teacher;
    }

    public void create(HrTeacher teacher) {
        validate(teacher);
        checkTeacherNo(teacher.getTeacherNo(), null);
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
        validate(teacher);
        checkTeacherNo(teacher.getTeacherNo(), id);
        teacher.setId(id);
        teacher.setVersion(existing.getVersion());
        if (!updateById(teacher)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    @Transactional
    public void delete(Long id) {
        if (getById(id) == null) {
            throw new BizException("教师不存在或已删除");
        }
        Long offerings = offeringMapper.selectCount(
                new LambdaQueryWrapper<EduOffering>().eq(EduOffering::getTeacherId, id));
        if (offerings != null && offerings > 0) {
            throw new BizException("该教师存在开课记录，请先删除开课或更换任课教师");
        }
        removeById(id);
    }

    private void validate(HrTeacher teacher) {
        if (!StringUtils.hasText(teacher.getTeacherNo())) {
            throw new BizException("教师工号不能为空");
        }
        if (!StringUtils.hasText(teacher.getName())) {
            throw new BizException("教师姓名不能为空");
        }
        teacher.setTeacherNo(teacher.getTeacherNo().trim());
        teacher.setName(teacher.getName().trim());
    }

    private void checkTeacherNo(String teacherNo, Long excludeId) {
        LambdaQueryWrapper<HrTeacher> wrapper = new LambdaQueryWrapper<HrTeacher>()
                .eq(HrTeacher::getTeacherNo, teacherNo);
        if (excludeId != null) {
            wrapper.ne(HrTeacher::getId, excludeId);
        }
        if (count(wrapper) > 0) {
            throw new BizException("教师工号已存在");
        }
    }
}
