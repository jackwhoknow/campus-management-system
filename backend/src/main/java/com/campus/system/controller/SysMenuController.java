package com.campus.system.controller;

import com.campus.common.R;
import com.campus.security.RequirePermission;
import com.campus.system.entity.SysMenu;
import com.campus.system.service.SysMenuService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/system/menus")
public class SysMenuController {

    private final SysMenuService menuService;

    public SysMenuController(SysMenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping
    @RequirePermission("system:user:view")
    public R<List<SysMenu>> tree() {
        return R.ok(menuService.listTree());
    }

    @PostMapping
    @RequirePermission("system:menu:add")
    public R<Void> create(@RequestBody SysMenu menu) {
        menuService.create(menu);
        return R.ok();
    }

    @PutMapping("/{id}")
    @RequirePermission("system:menu:edit")
    public R<Void> update(@PathVariable Long id, @RequestBody SysMenu menu) {
        menu.setId(id);
        menuService.update(menu);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("system:menu:delete")
    public R<Void> delete(@PathVariable Long id) {
        menuService.delete(id);
        return R.ok();
    }
}
