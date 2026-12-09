package com.campus.auth.service;

import com.campus.auth.vo.LoginVO;
import com.campus.common.BizException;
import com.campus.security.JwtUtil;
import com.campus.system.entity.SysMenu;
import com.campus.system.entity.SysRole;
import com.campus.system.entity.SysUser;
import com.campus.system.mapper.SysMenuMapper;
import com.campus.system.mapper.SysRoleMapper;
import com.campus.system.mapper.SysUserMapper;
import com.campus.system.service.SysMenuService;
import io.jsonwebtoken.Claims;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysMenuMapper menuMapper,
                       PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public LoginVO login(String username, String password) {
        SysUser user = userMapper.selectByUsername(username);
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new BizException(401, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "账号已停用，请联系管理员");
        }
        LoginVO vo = build(user);
        int tokenVersion = tokenVersion(user);
        vo.setToken(jwtUtil.createAccessToken(user.getId(), user.getUsername(), user.getRealName(),
                vo.getRoles(), vo.getPerms(), tokenVersion));
        vo.setRefreshToken(jwtUtil.createRefreshToken(user.getId(), tokenVersion));
        return vo;
    }

    public LoginVO refresh(String refreshToken) {
        Claims claims;
        try {
            claims = jwtUtil.parseRefresh(refreshToken);
        } catch (RuntimeException e) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        Long userId = Long.valueOf(claims.getSubject());
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在，请重新登录");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "账号已停用，请联系管理员");
        }
        Number claimVersion = claims.get("tv", Number.class);
        if (claimVersion == null || claimVersion.intValue() != tokenVersion(user)) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
        LoginVO vo = build(user);
        int currentVersion = tokenVersion(user);
        vo.setToken(jwtUtil.createAccessToken(user.getId(), user.getUsername(), user.getRealName(),
                vo.getRoles(), vo.getPerms(), currentVersion));
        vo.setRefreshToken(jwtUtil.createRefreshToken(user.getId(), currentVersion));
        return vo;
    }

    public void logout(Long userId) {
        userMapper.incrementTokenVersion(userId);
    }

    private int tokenVersion(SysUser user) {
        return user.getTokenVersion() == null ? 0 : user.getTokenVersion();
    }

    public LoginVO me(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在，请重新登录");
        }
        return build(user);
    }

    private LoginVO build(SysUser user) {
        List<SysRole> roles = roleMapper.selectByUserId(user.getId());
        List<String> roleCodes = roles.stream().map(SysRole::getCode).toList();
        List<String> perms = menuMapper.selectPermsByUserId(user.getId());
        List<SysMenu> menus = SysMenuService.buildTree(menuMapper.selectMenusByUserId(user.getId()));

        LoginVO vo = new LoginVO();
        LoginVO.UserInfo info = new LoginVO.UserInfo();
        info.setId(user.getId());
        info.setUsername(user.getUsername());
        info.setRealName(user.getRealName());
        vo.setUser(info);
        vo.setRoles(roleCodes);
        vo.setPerms(perms);
        vo.setMenus(menus);
        return vo;
    }
}
