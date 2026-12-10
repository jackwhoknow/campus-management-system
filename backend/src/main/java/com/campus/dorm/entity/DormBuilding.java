package com.campus.dorm.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@TableName("dorm_building")
public class DormBuilding extends LogicEntity {

    @NotBlank(message = "楼栋编号不能为空")
    @Size(max = 30, message = "楼栋编号长度不能超过 30")
    private String code;

    @NotBlank(message = "楼栋名称不能为空")
    @Size(max = 50, message = "楼栋名称长度不能超过 50")
    private String name;

    @Size(max = 10, message = "性别限制长度不能超过 10")
    private String gender;

    @Min(value = 1, message = "楼层数必须大于 0")
    @Max(value = 99, message = "楼层数不能超过 99")
    private Integer floors;

    @Size(max = 50, message = "管理员姓名长度不能超过 50")
    private String manager;

    @Size(max = 20, message = "联系电话长度不能超过 20")
    private String phone;
}
