package com.campus.dorm.controller;

import com.campus.common.PageResult;
import com.campus.common.R;
import com.campus.dorm.entity.DormAssignment;
import com.campus.dorm.entity.DormBuilding;
import com.campus.dorm.entity.DormRoom;
import com.campus.dorm.service.DormAssignmentService;
import com.campus.dorm.service.DormBuildingService;
import com.campus.dorm.service.DormRoomService;
import com.campus.dorm.vo.AssignmentVO;
import com.campus.dorm.vo.RoomVO;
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
@RequestMapping("/api/v1/dorm")
public class DormController {

    private final DormBuildingService buildingService;
    private final DormRoomService roomService;
    private final DormAssignmentService assignmentService;

    public DormController(DormBuildingService buildingService, DormRoomService roomService,
                          DormAssignmentService assignmentService) {
        this.buildingService = buildingService;
        this.roomService = roomService;
        this.assignmentService = assignmentService;
    }

    @GetMapping("/buildings")
    @RequirePermission("dorm:view")
    public R<PageResult<DormBuilding>> buildingPage(@RequestParam(defaultValue = "1") long page,
                                                    @RequestParam(defaultValue = "10") long size,
                                                    @RequestParam(required = false) String keyword) {
        return R.ok(buildingService.page(page, size, keyword));
    }

    @GetMapping("/buildings/all")
    @RequirePermission("dorm:view")
    public R<List<DormBuilding>> buildingAll() {
        return R.ok(buildingService.listAll());
    }

    @PostMapping("/buildings")
    @RequirePermission("dorm:building:add")
    public R<Void> buildingCreate(@RequestBody @Valid DormBuilding building) {
        buildingService.create(building);
        return R.ok();
    }

    @PutMapping("/buildings/{id}")
    @RequirePermission("dorm:building:edit")
    public R<Void> buildingUpdate(@PathVariable Long id, @RequestBody @Valid DormBuilding building) {
        buildingService.update(id, building);
        return R.ok();
    }

    @DeleteMapping("/buildings/{id}")
    @RequirePermission("dorm:building:delete")
    public R<Void> buildingDelete(@PathVariable Long id) {
        buildingService.delete(id);
        return R.ok();
    }

    @GetMapping("/rooms")
    @RequirePermission("dorm:view")
    public R<PageResult<RoomVO>> roomPage(@RequestParam(defaultValue = "1") long page,
                                          @RequestParam(defaultValue = "10") long size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Long buildingId) {
        return R.ok(roomService.page(page, size, keyword, buildingId));
    }

    @GetMapping("/rooms/options")
    public R<List<RoomVO>> roomOptions(@RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) Long buildingId) {
        return R.ok(roomService.options(keyword, buildingId));
    }

    @PostMapping("/rooms")
    @RequirePermission("dorm:room:add")
    public R<Void> roomCreate(@RequestBody @Valid DormRoom room) {
        roomService.create(room);
        return R.ok();
    }

    @PutMapping("/rooms/{id}")
    @RequirePermission("dorm:room:edit")
    public R<Void> roomUpdate(@PathVariable Long id, @RequestBody @Valid DormRoom room) {
        roomService.update(id, room);
        return R.ok();
    }

    @DeleteMapping("/rooms/{id}")
    @RequirePermission("dorm:room:delete")
    public R<Void> roomDelete(@PathVariable Long id) {
        roomService.delete(id);
        return R.ok();
    }

    @GetMapping("/assignments")
    @RequirePermission("dorm:view")
    public R<PageResult<AssignmentVO>> assignmentPage(@RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long size,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) Long buildingId) {
        return R.ok(assignmentService.page(page, size, keyword, buildingId));
    }

    @PostMapping("/assignments")
    @RequirePermission("dorm:assignment:add")
    public R<Void> assignmentCreate(@RequestBody @Valid DormAssignment assignment) {
        assignmentService.create(assignment);
        return R.ok();
    }

    @PutMapping("/assignments/{id}")
    @RequirePermission("dorm:assignment:edit")
    public R<Void> assignmentUpdate(@PathVariable Long id, @RequestBody @Valid DormAssignment assignment) {
        assignmentService.update(id, assignment);
        return R.ok();
    }

    @PostMapping("/assignments/{id}/checkout")
    @RequirePermission("dorm:assignment:edit")
    public R<Void> assignmentCheckout(@PathVariable Long id) {
        assignmentService.checkout(id);
        return R.ok();
    }

    @DeleteMapping("/assignments/{id}")
    @RequirePermission("dorm:assignment:delete")
    public R<Void> assignmentDelete(@PathVariable Long id) {
        assignmentService.removeById(id);
        return R.ok();
    }
}
