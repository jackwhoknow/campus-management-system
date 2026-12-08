package com.campus.student.vo;

import com.campus.student.entity.OrgClass;
import lombok.Data;

@Data
public class OrgClassVO extends OrgClass {
    private String majorName;
    private String deptName;
}
