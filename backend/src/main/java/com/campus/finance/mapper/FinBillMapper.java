package com.campus.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.finance.entity.FinBill;
import com.campus.finance.vo.BillVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper
public interface FinBillMapper extends BaseMapper<FinBill> {

    @Select("""
            <script>
            SELECT f.*, s.student_no, s.name AS student_name, c.name AS class_name
            FROM fin_bill f
            LEFT JOIN stu_student s ON s.id = f.student_id
            LEFT JOIN org_class c ON c.id = s.class_id
            <where>
              AND f.deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (s.name LIKE CONCAT('%', #{keyword}, '%')
                     OR s.student_no LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="status != null">AND f.status = #{status}</if>
              <if test="semester != null and semester != ''">AND f.semester = #{semester}</if>
              <if test="studentId != null">AND f.student_id = #{studentId}</if>
              <if test="feeType != null and feeType != ''">AND f.fee_type = #{feeType}</if>
            </where>
            ORDER BY f.id DESC
            </script>
            """)
    IPage<BillVO> selectPageVO(Page<BillVO> page,
                               @Param("keyword") String keyword,
                               @Param("status") Integer status,
                               @Param("semester") String semester,
                               @Param("studentId") Long studentId,
                               @Param("feeType") String feeType);

    @Update("""
            UPDATE fin_bill
            SET paid_amount = paid_amount + #{payAmount},
                status = CASE WHEN paid_amount + #{payAmount} >= amount THEN 3 ELSE 2 END,
                update_time = NOW()
            WHERE id = #{id} AND deleted = 0
              AND paid_amount + #{payAmount} <= amount
            """)
    int payAtomic(@Param("id") Long id, @Param("payAmount") BigDecimal payAmount);
}
