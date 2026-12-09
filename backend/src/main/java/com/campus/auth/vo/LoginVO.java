package com.campus.auth.vo;

import com.campus.system.entity.SysMenu;
import lombok.Data;

import java.util.List;

@Data
public class LoginVO {

    private String token;
    private String refreshToken;
    private UserInfo user;
    private List<String> roles;
    private List<String> perms;
    private List<SysMenu> menus;

    @Data
    public static class UserInfo {
        private Long id;
        private String username;
        private String realName;
    }
}
