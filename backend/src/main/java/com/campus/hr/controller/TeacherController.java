package com.campus.hr.controller;

import com.campus.common.PageResult;
import com.campus.common.R;
import com.campus.hr.entity.HrTeacher;
import com.campus.hr.service.TeacherService;
import com.campus.hr.vo.TeacherVO;
import com.campus.security.RequirePermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teachers")
public class TeacherController {

    private final TeacherService teacherService;

    public TeacherController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    @GetMapping
    @RequirePermission("hr:view")
    public R<PageResult<TeacherVO>> page(@RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Long deptId,
                                         @RequestParam(required = false) String title) {
        return R.ok(teacherService.page(page, size, keyword, deptId, title));
    }

    @GetMapping("/options")
    public R<List<TeacherVO>> options(@RequestParam(required = false) String keyword) {
        return R.ok(teacherService.options(keyword));
    }

    @GetMapping("/{id}")
    @RequirePermission("hr:view")
    public R<TeacherVO> detail(@PathVariable Long id) {
        return R.ok(teacherService.detail(id));
    }

    @PostMapping
    @RequirePermission("hr:teacher:add")
    public R<Void> create(@RequestBody @Valid HrTeacher teacher) {
        teacherService.create(teacher);
        return R.ok();
    }

    @PutMapping("/{id}")
    @RequirePermission("hr:teacher:edit")
    public R<Void> update(@PathVariable Long id, @RequestBody @Valid HrTeacher teacher) {
        teacherService.update(id, teacher);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("hr:teacher:delete")
    public R<Void> delete(@PathVariable Long id) {
        teacherService.delete(id);
        return R.ok();
    }
}
