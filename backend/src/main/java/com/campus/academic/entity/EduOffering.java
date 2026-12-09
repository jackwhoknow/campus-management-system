package com.campus.academic.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("edu_offering")
public class EduOffering extends LogicEntity {

    private Long courseId;
    private Long teacherId;
    private String semester;
    private String classTime;
    private String location;
    private Integer capacity;
    private Integer status;
}
