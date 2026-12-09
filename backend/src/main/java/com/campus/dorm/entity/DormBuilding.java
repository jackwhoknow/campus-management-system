package com.campus.dorm.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("dorm_building")
public class DormBuilding extends LogicEntity {

    private String code;
    private String name;
    private String gender;
    private Integer floors;
    private String manager;
    private String phone;
}
