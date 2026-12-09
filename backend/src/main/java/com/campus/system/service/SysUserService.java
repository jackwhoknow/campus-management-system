package com.campus.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.system.entity.SysUser;
import com.campus.system.entity.SysUserRole;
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
    private final PasswordEncoder passwordEncoder;

    public SysUserService(SysUserRoleMapper userRoleMapper, PasswordEncoder passwordEncoder) {
        this.userRoleMapper = userRoleMapper;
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
        existing.setRealName(user.getRealName());
        existing.setPhone(user.getPhone());
        existing.setEmail(user.getEmail());
        existing.setStatus(user.getStatus() == null ? 1 : user.getStatus());
        if (StringUtils.hasText(user.getPassword())) {
            existing.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        updateById(existing);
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
        String raw = StringUtils.hasText(password) ? password : "123456";
        user.setPassword(passwordEncoder.encode(raw));
        updateById(user);
    }

    @Transactional
    public void delete(Long id) {
        if (id == 1L) {
            throw new BizException("内置管理员账号不允许删除");
        }
        removeById(id);
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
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
