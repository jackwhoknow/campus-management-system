package com.campus.academic.controller;

import com.campus.academic.dto.EnrollmentRequest;
import com.campus.academic.dto.ScoreBatchRequest;
import com.campus.academic.dto.ScoreRequest;
import com.campus.academic.service.EnrollmentService;
import com.campus.academic.vo.EnrollmentVO;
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
@RequestMapping("/api/v1/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @GetMapping
    @RequirePermission("academic:view")
    public R<PageResult<EnrollmentVO>> page(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) Long offeringId,
                                            @RequestParam(required = false) String semester) {
        return R.ok(enrollmentService.page(page, size, keyword, offeringId, semester));
    }

    @PostMapping
    @RequirePermission("academic:enrollment:add")
    public R<Void> enroll(@RequestBody @Valid EnrollmentRequest request) {
        enrollmentService.enroll(request);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("academic:enrollment:delete")
    public R<Void> delete(@PathVariable Long id) {
        enrollmentService.removeById(id);
        return R.ok();
    }

    @PutMapping("/{id}/score")
    @RequirePermission("academic:grade:edit")
    public R<Void> updateScore(@PathVariable Long id, @RequestBody @Valid ScoreRequest request) {
        enrollmentService.updateScore(id, request.getScore());
        return R.ok();
    }

    @PutMapping("/scores")
    @RequirePermission("academic:grade:edit")
    public R<Void> updateScores(@RequestBody @Valid ScoreBatchRequest request) {
        enrollmentService.updateScores(request.getItems());
        return R.ok();
    }

    @GetMapping("/transcript")
    @RequirePermission("academic:view")
    public R<List<EnrollmentVO>> transcript(@RequestParam Long studentId,
                                            @RequestParam(required = false) String semester) {
        return R.ok(enrollmentService.transcript(studentId, semester));
    }
}
