package com.campus.student.entity;

import com.campus.common.LogicEntity;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@TableName("org_class")
public class OrgClass extends LogicEntity {

    @NotBlank(message = "班级名称不能为空")
    @Size(max = 100, message = "班级名称长度不能超过 100")
    private String name;

    @NotNull(message = "请选择所属专业")
    private Long majorId;

    @Min(value = 1900, message = "年级不能早于 1900")
    @Max(value = 2100, message = "年级不能晚于 2100")
    private Integer gradeYear;

    @Size(max = 50, message = "辅导员姓名长度不能超过 50")
    private String counselor;

    private Integer sort;
}
