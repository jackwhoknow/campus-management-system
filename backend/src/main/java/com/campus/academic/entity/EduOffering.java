package com.campus.academic.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("edu_offering")
public class EduOffering extends LogicEntity {

    private Long courseId;
    private Long teacherId;

    @NotBlank(message = "学期不能为空")
    @Size(max = 30, message = "学期长度不能超过 30")
    private String semester;

    @Size(max = 100, message = "上课时间长度不能超过 100")
    private String classTime;

    @Size(max = 100, message = "上课地点长度不能超过 100")
    private String location;

    @Min(value = 1, message = "容量必须大于 0")
    @Max(value = 1000, message = "容量不能超过 1000")
    private Integer capacity;

    private Integer status;
}
