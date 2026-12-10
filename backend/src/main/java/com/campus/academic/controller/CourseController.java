package com.campus.academic.controller;

import com.campus.academic.entity.EduCourse;
import com.campus.academic.service.CourseService;
import com.campus.academic.vo.CourseVO;
import com.campus.common.PageResult;
import com.campus.common.R;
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
@RequestMapping("/api/v1/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    @RequirePermission("academic:view")
    public R<PageResult<CourseVO>> page(@RequestParam(defaultValue = "1") long page,
                                        @RequestParam(defaultValue = "10") long size,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) Long deptId,
                                        @RequestParam(required = false) String courseType) {
        return R.ok(courseService.page(page, size, keyword, deptId, courseType));
    }

    @GetMapping("/options")
    public R<List<EduCourse>> options(@RequestParam(required = false) String keyword) {
        return R.ok(courseService.options(keyword));
    }

    @PostMapping
    @RequirePermission("academic:course:add")
    public R<Void> create(@RequestBody @Valid EduCourse course) {
        courseService.create(course);
        return R.ok();
    }

    @PutMapping("/{id}")
    @RequirePermission("academic:course:edit")
    public R<Void> update(@PathVariable Long id, @RequestBody @Valid EduCourse course) {
        courseService.update(id, course);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("academic:course:delete")
    public R<Void> delete(@PathVariable Long id) {
        courseService.delete(id);
        return R.ok();
    }
}
