package com.campus.security;

import lombok.Data;

import java.util.HashSet;
import java.util.Set;

@Data
public class CurrentUser {
    private Long id;
    private String username;
    private String realName;
    private Set<String> roles = new HashSet<>();
    private Set<String> perms = new HashSet<>();

    public boolean isSuperAdmin() {
        return roles.contains("SUPER_ADMIN");
    }
}
