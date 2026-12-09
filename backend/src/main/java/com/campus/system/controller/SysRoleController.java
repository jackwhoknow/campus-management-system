package com.campus.system.controller;

import com.campus.common.PageResult;
import com.campus.common.R;
import com.campus.security.RequirePermission;
import com.campus.system.entity.SysRole;
import com.campus.system.service.SysRoleService;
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
@RequestMapping("/api/v1/system/roles")
public class SysRoleController {

    private final SysRoleService roleService;

    public SysRoleController(SysRoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    @RequirePermission("system:user:view")
    public R<PageResult<SysRole>> page(@RequestParam(defaultValue = "1") long page,
                                       @RequestParam(defaultValue = "10") long size,
                                       @RequestParam(required = false) String keyword) {
        return R.ok(roleService.page(page, size, keyword));
    }

    @GetMapping("/all")
    @RequirePermission("system:user:view")
    public R<List<SysRole>> all() {
        return R.ok(roleService.listAll());
    }

    @GetMapping("/{id}")
    @RequirePermission("system:user:view")
    public R<SysRole> detail(@PathVariable Long id) {
        return R.ok(roleService.detail(id));
    }

    @PostMapping
    @RequirePermission("system:role:add")
    public R<Void> create(@RequestBody SysRole role) {
        roleService.create(role);
        return R.ok();
    }

    @PutMapping("/{id}")
    @RequirePermission("system:role:edit")
    public R<Void> update(@PathVariable Long id, @RequestBody SysRole role) {
        role.setId(id);
        roleService.update(role);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("system:role:delete")
    public R<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return R.ok();
    }
}
