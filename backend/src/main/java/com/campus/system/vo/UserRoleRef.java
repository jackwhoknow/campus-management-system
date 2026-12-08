package com.campus.system.vo;

import lombok.Data;

@Data
public class UserRoleRef {
    private Long userId;
    private Long roleId;
    private String roleName;
}
