package com.campus.dorm.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("dorm_room")
public class DormRoom extends LogicEntity {

    private Long buildingId;
    private String roomNo;
    private Integer capacity;
    private Integer status;
}
