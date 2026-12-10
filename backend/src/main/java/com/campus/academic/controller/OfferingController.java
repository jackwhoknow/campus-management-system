package com.campus.academic.controller;

import com.campus.academic.entity.EduOffering;
import com.campus.academic.service.OfferingService;
import com.campus.academic.vo.OfferingVO;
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
@RequestMapping("/api/v1/offerings")
public class OfferingController {

    private final OfferingService offeringService;

    public OfferingController(OfferingService offeringService) {
        this.offeringService = offeringService;
    }

    @GetMapping
    @RequirePermission("academic:view")
    public R<PageResult<OfferingVO>> page(@RequestParam(defaultValue = "1") long page,
                                          @RequestParam(defaultValue = "10") long size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) String semester,
                                          @RequestParam(required = false) Long courseId,
                                          @RequestParam(required = false) Long teacherId) {
        return R.ok(offeringService.page(page, size, keyword, semester, courseId, teacherId));
    }

    @GetMapping("/options")
    public R<List<OfferingVO>> options(@RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) String semester) {
        return R.ok(offeringService.options(keyword, semester));
    }

    @PostMapping
    @RequirePermission("academic:offering:add")
    public R<Void> create(@RequestBody @Valid EduOffering offering) {
        offeringService.create(offering);
        return R.ok();
    }

    @PutMapping("/{id}")
    @RequirePermission("academic:offering:edit")
    public R<Void> update(@PathVariable Long id, @RequestBody @Valid EduOffering offering) {
        offeringService.update(id, offering);
        return R.ok();
    }

    @PutMapping("/{id}/status")
    @RequirePermission("academic:offering:edit")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        offeringService.updateStatus(id, status);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("academic:offering:delete")
    public R<Void> delete(@PathVariable Long id) {
        offeringService.delete(id);
        return R.ok();
    }
}
