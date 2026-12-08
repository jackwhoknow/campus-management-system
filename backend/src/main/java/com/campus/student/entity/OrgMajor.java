package com.campus.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("org_major")
public class OrgMajor {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private Long deptId;
    private Integer duration;
    private String degree;
}
