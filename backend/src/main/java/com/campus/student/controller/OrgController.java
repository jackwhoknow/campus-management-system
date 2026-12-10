package com.campus.student.controller;

import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.common.R;
import com.campus.security.RequirePermission;
import com.campus.student.entity.OrgClass;
import com.campus.student.entity.OrgDept;
import com.campus.student.entity.OrgMajor;
import com.campus.student.service.OrgClassService;
import com.campus.student.service.OrgDeptService;
import com.campus.student.service.OrgMajorService;
import com.campus.student.vo.OrgClassVO;
import com.campus.student.vo.OrgMajorVO;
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
@RequestMapping("/api/v1/org")
public class OrgController {

    private final OrgDeptService deptService;
    private final OrgMajorService majorService;
    private final OrgClassService classService;

    public OrgController(OrgDeptService deptService, OrgMajorService majorService, OrgClassService classService) {
        this.deptService = deptService;
        this.majorService = majorService;
        this.classService = classService;
    }

    @GetMapping("/depts")
    public R<PageResult<OrgDept>> deptPage(@RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size,
                                           @RequestParam(required = false) String keyword) {
        return R.ok(deptService.page(page, size, keyword));
    }

    @GetMapping("/depts/all")
    public R<List<OrgDept>> deptAll() {
        return R.ok(deptService.listAll());
    }

    @PostMapping("/depts")
    @RequirePermission("student:org:add")
    public R<Void> deptCreate(@RequestBody @Valid OrgDept dept) {
        deptService.save(dept);
        return R.ok();
    }

    @PutMapping("/depts/{id}")
    @RequirePermission("student:org:edit")
    public R<Void> deptUpdate(@PathVariable Long id, @RequestBody @Valid OrgDept dept) {
        OrgDept existing = deptService.getById(id);
        if (existing == null) {
            throw new BizException("院系不存在");
        }
        dept.setId(id);
        dept.setVersion(existing.getVersion());
        if (!deptService.updateById(dept)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
        return R.ok();
    }

    @DeleteMapping("/depts/{id}")
    @RequirePermission("student:org:delete")
    public R<Void> deptDelete(@PathVariable Long id) {
        deptService.delete(id);
        return R.ok();
    }

    @GetMapping("/majors")
    public R<PageResult<OrgMajorVO>> majorPage(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Long deptId) {
        return R.ok(majorService.page(page, size, keyword, deptId));
    }

    @GetMapping("/majors/all")
    public R<List<OrgMajorVO>> majorAll(@RequestParam(required = false) Long deptId) {
        return R.ok(majorService.listAll(deptId));
    }

    @PostMapping("/majors")
    @RequirePermission("student:org:add")
    public R<Void> majorCreate(@RequestBody @Valid OrgMajor major) {
        majorService.save(major);
        return R.ok();
    }

    @PutMapping("/majors/{id}")
    @RequirePermission("student:org:edit")
    public R<Void> majorUpdate(@PathVariable Long id, @RequestBody @Valid OrgMajor major) {
        OrgMajor existing = majorService.getById(id);
        if (existing == null) {
            throw new BizException("专业不存在");
        }
        major.setId(id);
        major.setVersion(existing.getVersion());
        if (!majorService.updateById(major)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
        return R.ok();
    }

    @DeleteMapping("/majors/{id}")
    @RequirePermission("student:org:delete")
    public R<Void> majorDelete(@PathVariable Long id) {
        majorService.delete(id);
        return R.ok();
    }

    @GetMapping("/classes")
    public R<PageResult<OrgClassVO>> classPage(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Long majorId) {
        return R.ok(classService.page(page, size, keyword, majorId));
    }

    @GetMapping("/classes/all")
    public R<List<OrgClassVO>> classAll(@RequestParam(required = false) Long majorId) {
        return R.ok(classService.listAll(majorId));
    }

    @PostMapping("/classes")
    @RequirePermission("student:org:add")
    public R<Void> classCreate(@RequestBody @Valid OrgClass clazz) {
        classService.save(clazz);
        return R.ok();
    }

    @PutMapping("/classes/{id}")
    @RequirePermission("student:org:edit")
    public R<Void> classUpdate(@PathVariable Long id, @RequestBody @Valid OrgClass clazz) {
        OrgClass existing = classService.getById(id);
        if (existing == null) {
            throw new BizException("班级不存在");
        }
        clazz.setId(id);
        clazz.setVersion(existing.getVersion());
        if (!classService.updateById(clazz)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
        return R.ok();
    }

    @DeleteMapping("/classes/{id}")
    @RequirePermission("student:org:delete")
    public R<Void> classDelete(@PathVariable Long id) {
        classService.delete(id);
        return R.ok();
    }
}
