package com.campus.dorm.vo;

import com.campus.dorm.entity.DormAssignment;
import lombok.Data;

@Data
public class AssignmentVO extends DormAssignment {
    private String studentNo;
    private String studentName;
    private Long buildingId;
    private String buildingName;
    private String roomNo;
}
