package com.campus.academic.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ScoreBatchRequest {

    @NotEmpty(message = "请选择要录入的成绩")
    @Valid
    private List<Item> items;

    @Data
    public static class Item {

        @NotNull(message = "选课记录不能为空")
        private Long id;

        @NotNull(message = "请输入成绩")
        @DecimalMin(value = "0", message = "成绩不能小于 0")
        @DecimalMax(value = "100", message = "成绩不能大于 100")
        private BigDecimal score;
    }
}
