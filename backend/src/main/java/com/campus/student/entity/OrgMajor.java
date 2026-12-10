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
@TableName("org_major")
public class OrgMajor extends LogicEntity {

    @NotBlank(message = "专业编码不能为空")
    @Size(max = 50, message = "专业编码长度不能超过 50")
    private String code;

    @NotBlank(message = "专业名称不能为空")
    @Size(max = 100, message = "专业名称长度不能超过 100")
    private String name;

    @NotNull(message = "请选择所属院系")
    private Long deptId;

    @Min(value = 1, message = "学制必须大于 0")
    @Max(value = 10, message = "学制不能超过 10 年")
    private Integer duration;

    @Size(max = 20, message = "学位类型长度不能超过 20")
    private String degree;
}
