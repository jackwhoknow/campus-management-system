package com.campus.student.controller;

import com.campus.common.PageResult;
import com.campus.common.R;
import com.campus.security.RequirePermission;
import com.campus.student.entity.StuStudent;
import com.campus.student.service.StudentService;
import com.campus.student.vo.StudentOption;
import com.campus.student.vo.StudentVO;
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
@RequestMapping("/api/v1/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping
    @RequirePermission("student:view")
    public R<PageResult<StudentVO>> page(@RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Long deptId,
                                         @RequestParam(required = false) Long majorId,
                                         @RequestParam(required = false) Long classId) {
        return R.ok(studentService.page(page, size, keyword, deptId, majorId, classId));
    }

    @GetMapping("/{id}")
    @RequirePermission("student:view")
    public R<StudentVO> detail(@PathVariable Long id) {
        return R.ok(studentService.detail(id));
    }

    @GetMapping("/options")
    @RequirePermission("student:view")
    public R<List<StudentOption>> options(@RequestParam(required = false) String keyword) {
        return R.ok(studentService.options(keyword));
    }

    @PostMapping
    @RequirePermission("student:student:add")
    public R<Void> create(@RequestBody @Valid StuStudent student) {
        studentService.create(student);
        return R.ok();
    }

    @PutMapping("/{id}")
    @RequirePermission("student:student:edit")
    public R<Void> update(@PathVariable Long id, @RequestBody @Valid StuStudent student) {
        studentService.update(id, student);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("student:student:delete")
    public R<Void> delete(@PathVariable Long id) {
        studentService.delete(id);
        return R.ok();
    }
}
