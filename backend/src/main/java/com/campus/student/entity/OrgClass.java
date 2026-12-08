package com.campus.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("org_class")
public class OrgClass {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Long majorId;
    private Integer gradeYear;
    private String counselor;
    private Integer sort;
}
