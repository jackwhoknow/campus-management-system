package com.campus.academic.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EnrollmentRequest {

    @NotNull(message = "请选择学生")
    private Long studentId;

    @NotNull(message = "请选择开课")
    private Long offeringId;
}
