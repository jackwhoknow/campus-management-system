package com.campus.dorm.vo;

import com.campus.dorm.entity.DormRoom;
import lombok.Data;

@Data
public class RoomVO extends DormRoom {
    private String buildingName;
    private String gender;
    private Long occupied;
}
