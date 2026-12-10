package com.campus.student.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@TableName("org_dept")
public class OrgDept extends LogicEntity {

    @NotBlank(message = "院系编码不能为空")
    @Size(max = 50, message = "院系编码长度不能超过 50")
    private String code;

    @NotBlank(message = "院系名称不能为空")
    @Size(max = 100, message = "院系名称长度不能超过 100")
    private String name;

    @Size(max = 50, message = "院长姓名长度不能超过 50")
    private String dean;

    @Size(max = 20, message = "联系电话长度不能超过 20")
    private String phone;

    private Integer sort;
}
