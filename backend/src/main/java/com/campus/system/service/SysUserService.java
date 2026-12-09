package com.campus.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.security.AuthContext;
import com.campus.security.CurrentUser;
import com.campus.system.entity.SysRole;
import com.campus.system.entity.SysUser;
import com.campus.system.entity.SysUserRole;
import com.campus.system.mapper.SysRoleMapper;
import com.campus.system.mapper.SysUserMapper;
import com.campus.system.mapper.SysUserRoleMapper;
import com.campus.system.vo.UserRoleRef;
import com.campus.system.vo.UserVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SysUserService extends ServiceImpl<SysUserMapper, SysUser> {

    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;

    public SysUserService(SysUserRoleMapper userRoleMapper, SysRoleMapper roleMapper,
                          PasswordEncoder passwordEncoder) {
        this.userRoleMapper = userRoleMapper;
        this.roleMapper = roleMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public PageResult<UserVO> page(long page, long size, String keyword) {
        IPage<UserVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword);
        List<Long> ids = result.getRecords().stream().map(UserVO::getId).toList();
        if (!ids.isEmpty()) {
            Map<Long, List<UserRoleRef>> grouped = baseMapper.selectUserRoles(ids).stream()
                    .collect(Collectors.groupingBy(UserRoleRef::getUserId));
            result.getRecords().forEach(u -> {
                List<UserRoleRef> refs = grouped.getOrDefault(u.getId(), List.of());
                u.setRoleIds(refs.stream().map(UserRoleRef::getRoleId).toList());
                u.setRoleNames(refs.stream().map(UserRoleRef::getRoleName).toList());
            });
        }
        return PageResult.of(result);
    }

    @Transactional
    public void create(SysUser user) {
        if (!StringUtils.hasText(user.getUsername())) {
            throw new BizException("登录账号不能为空");
        }
        Long exists = lambdaQuery().eq(SysUser::getUsername, user.getUsername()).count();
        if (exists != null && exists > 0) {
            throw new BizException("登录账号已存在");
        }
        if (!StringUtils.hasText(user.getPassword())) {
            user.setPassword("123456");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        validateRoleAssignment(user.getRoleIds());
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        save(user);
        assignRoles(user.getId(), user.getRoleIds());
    }

    @Transactional
    public void update(Long id, SysUser user) {
        SysUser existing = getById(id);
        if (existing == null) {
            throw new BizException("用户不存在");
        }
        ensureCanManageTarget(existing);
        validateRoleAssignment(user.getRoleIds());
        existing.setRealName(user.getRealName());
        existing.setPhone(user.getPhone());
        existing.setEmail(user.getEmail());
        existing.setStatus(user.getStatus() == null ? 1 : user.getStatus());
        if (StringUtils.hasText(user.getPassword())) {
            existing.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        if (!updateById(existing)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
        if (user.getRoleIds() != null) {
            userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
            assignRoles(id, user.getRoleIds());
        }
    }

    @Transactional
    public void resetPassword(Long id, String password) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        ensureCanManageTarget(user);
        String raw = StringUtils.hasText(password) ? password : "123456";
        user.setPassword(passwordEncoder.encode(raw));
        if (!updateById(user)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    @Transactional
    public void delete(Long id) {
        SysUser target = getById(id);
        if (target == null) {
            throw new BizException("用户不存在");
        }
        ensureCanManageTarget(target);
        if (id == 1L) {
            throw new BizException("内置管理员账号不允许删除");
        }
        removeById(id);
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
    }

    private void validateRoleAssignment(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        List<Long> distinctIds = roleIds.stream().filter(id -> id != null).distinct().toList();
        List<SysRole> roles = roleMapper.selectBatchIds(distinctIds);
        if (roles.size() != distinctIds.size()) {
            throw new BizException("角色不存在");
        }
        boolean assigningSuper = roles.stream().anyMatch(role -> "SUPER_ADMIN".equals(role.getCode()));
        if (assigningSuper && !isCurrentSuperAdmin()) {
            throw new BizException(403, "只有超级管理员可以分配 SUPER_ADMIN 角色");
        }
    }

    private void ensureCanManageTarget(SysUser target) {
        if (isCurrentSuperAdmin()) {
            return;
        }
        if (target.getId() != null && target.getId() == 1L) {
            throw new BizException(403, "只有超级管理员可以操作内置管理员账号");
        }
        boolean targetSuper = roleMapper.selectByUserId(target.getId()).stream()
                .anyMatch(role -> "SUPER_ADMIN".equals(role.getCode()));
        if (targetSuper) {
            throw new BizException(403, "只有超级管理员可以操作超级管理员账号");
        }
    }

    private boolean isCurrentSuperAdmin() {
        CurrentUser current = AuthContext.get();
        return current != null && current.isSuperAdmin();
    }

    private void assignRoles(Long userId, List<Long> roleIds) {
        if (roleIds == null) {
            return;
        }
        for (Long roleId : roleIds) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            userRoleMapper.insert(ur);
        }
    }
}
