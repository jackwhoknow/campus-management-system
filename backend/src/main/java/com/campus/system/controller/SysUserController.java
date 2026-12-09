package com.campus.system.controller;

import com.campus.common.PageResult;
import com.campus.common.R;
import com.campus.security.RequirePermission;
import com.campus.system.entity.SysUser;
import com.campus.system.service.SysUserService;
import com.campus.system.vo.UserVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system/users")
public class SysUserController {

    private final SysUserService userService;

    public SysUserController(SysUserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @RequirePermission("system:user:view")
    public R<PageResult<UserVO>> page(@RequestParam(defaultValue = "1") long page,
                                      @RequestParam(defaultValue = "10") long size,
                                      @RequestParam(required = false) String keyword) {
        return R.ok(userService.page(page, size, keyword));
    }

    @PostMapping
    @RequirePermission("system:user:add")
    public R<Void> create(@RequestBody SysUser user) {
        userService.create(user);
        return R.ok();
    }

    @PutMapping("/{id}")
    @RequirePermission("system:user:edit")
    public R<Void> update(@PathVariable Long id, @RequestBody SysUser user) {
        userService.update(id, user);
        return R.ok();
    }

    @PostMapping("/{id}/reset-password")
    @RequirePermission("system:user:edit")
    public R<Void> resetPassword(@PathVariable Long id,
                                 @RequestParam(required = false) String password) {
        userService.resetPassword(id, password);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("system:user:delete")
    public R<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return R.ok();
    }
}
