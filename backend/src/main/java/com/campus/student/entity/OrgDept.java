package com.campus.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("org_dept")
public class OrgDept {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String dean;
    private String phone;
    private Integer sort;
}
