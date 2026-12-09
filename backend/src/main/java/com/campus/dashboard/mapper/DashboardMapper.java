package com.campus.dashboard.mapper;

import com.campus.dashboard.vo.NameValue;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface DashboardMapper {

    @Select("""
            SELECT d.name AS name, COUNT(s.id) AS cnt
            FROM org_dept d
            LEFT JOIN stu_student s ON s.dept_id = d.id AND s.status = 1 AND s.deleted = 0
            WHERE d.deleted = 0
            GROUP BY d.id, d.name
            ORDER BY d.id
            """)
    List<NameValue> deptStudentCount();

    @Select("""
            SELECT CASE status
                     WHEN 1 THEN '未缴'
                     WHEN 2 THEN '部分缴纳'
                     ELSE '已缴清'
                   END AS name,
                   COUNT(*) AS cnt
            FROM fin_bill
            WHERE deleted = 0
            GROUP BY status
            ORDER BY status
            """)
    List<NameValue> billStatusCount();

    @Select("SELECT COALESCE(SUM(amount - paid_amount), 0) FROM fin_bill WHERE status <> 3 AND deleted = 0")
    BigDecimal unpaidAmount();

    @Select("SELECT COUNT(*) FROM dorm_assignment WHERE status = 1")
    Long occupiedBeds();
}
