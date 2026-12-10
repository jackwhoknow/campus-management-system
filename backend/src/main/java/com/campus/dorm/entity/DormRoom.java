package com.campus.dorm.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@TableName("dorm_room")
public class DormRoom extends LogicEntity {

    private Long buildingId;

    @NotBlank(message = "房间号不能为空")
    @Size(max = 30, message = "房间号长度不能超过 30")
    private String roomNo;

    @Min(value = 1, message = "房间容量必须大于 0")
    @Max(value = 100, message = "房间容量不能超过 100")
    private Integer capacity;

    private Integer status;
}
