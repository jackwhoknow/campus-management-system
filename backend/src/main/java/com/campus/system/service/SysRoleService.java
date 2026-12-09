package com.campus.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.system.entity.SysRole;
import com.campus.system.entity.SysRoleMenu;
import com.campus.system.entity.SysUserRole;
import com.campus.system.mapper.SysRoleMapper;
import com.campus.system.mapper.SysRoleMenuMapper;
import com.campus.system.mapper.SysUserRoleMapper;
import com.campus.system.vo.UserRoleRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class SysRoleService extends ServiceImpl<SysRoleMapper, SysRole> {

    private final SysRoleMenuMapper roleMenuMapper;
    private final SysUserRoleMapper userRoleMapper;

    public SysRoleService(SysRoleMenuMapper roleMenuMapper, SysUserRoleMapper userRoleMapper) {
        this.roleMenuMapper = roleMenuMapper;
        this.userRoleMapper = userRoleMapper;
    }

    public PageResult<SysRole> page(long page, long size, String keyword) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SysRole::getName, keyword).or().like(SysRole::getCode, keyword));
        }
        wrapper.orderByAsc(SysRole::getId);
        IPage<SysRole> result = page(new Page<>(page, size), wrapper);
        return PageResult.of(result);
    }

    public List<SysRole> listAll() {
        return lambdaQuery().orderByAsc(SysRole::getId).list();
    }

    public SysRole detail(Long id) {
        SysRole role = getById(id);
        if (role == null) {
            throw new BizException("角色不存在");
        }
        role.setMenuIds(baseMapper.selectMenuIds(id));
        return role;
    }

    @Transactional
    public void create(SysRole role) {
        save(role);
        assignMenus(role.getId(), role.getMenuIds());
    }

    @Transactional
    public void update(SysRole role) {
        SysRole existing = getById(role.getId());
        if (existing == null) {
            throw new BizException("角色不存在");
        }
        role.setVersion(existing.getVersion());
        if (!updateById(role)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
        if (role.getMenuIds() != null) {
            roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, role.getId()));
            assignMenus(role.getId(), role.getMenuIds());
        }
    }

    @Transactional
    public void delete(Long id) {
        if (id == 1L) {
            throw new BizException("超级管理员角色不允许删除");
        }
        Long used = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, id));
        if (used != null && used > 0) {
            throw new BizException("该角色已分配给用户，不能删除");
        }
        removeById(id);
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
    }

    private void assignMenus(Long roleId, List<Long> menuIds) {
        if (menuIds == null) {
            return;
        }
        for (Long menuId : menuIds) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(roleId);
            rm.setMenuId(menuId);
            roleMenuMapper.insert(rm);
        }
    }
}
