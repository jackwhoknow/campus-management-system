package com.campus.dorm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.dorm.entity.DormRoom;
import com.campus.dorm.vo.RoomVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DormRoomMapper extends BaseMapper<DormRoom> {

    @Select("""
            <script>
            SELECT r.*, b.name AS building_name, b.gender AS gender,
                   (SELECT COUNT(*) FROM dorm_assignment a
                     WHERE a.room_id = r.id AND a.status = 1) AS occupied
            FROM dorm_room r
            LEFT JOIN dorm_building b ON b.id = r.building_id
            <where>
              AND r.deleted = 0
              <if test="keyword != null and keyword != ''">
                AND (r.room_no LIKE CONCAT('%', #{keyword}, '%') OR b.name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="buildingId != null">AND r.building_id = #{buildingId}</if>
            </where>
            ORDER BY r.building_id, r.room_no
            </script>
            """)
    IPage<RoomVO> selectPageVO(Page<RoomVO> page,
                               @Param("keyword") String keyword,
                               @Param("buildingId") Long buildingId);

    @Select("""
            <script>
            SELECT r.id, r.building_id, r.room_no, r.capacity, r.status,
                   b.name AS building_name, b.gender AS gender,
                   (SELECT COUNT(*) FROM dorm_assignment a
                     WHERE a.room_id = r.id AND a.status = 1) AS occupied
            FROM dorm_room r
            LEFT JOIN dorm_building b ON b.id = r.building_id
            <where>
              AND r.deleted = 0
              <if test="buildingId != null">AND r.building_id = #{buildingId}</if>
              <if test="keyword != null and keyword != ''">
                AND (r.room_no LIKE CONCAT('%', #{keyword}, '%') OR b.name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY r.building_id, r.room_no LIMIT 50
            </script>
            """)
    List<RoomVO> selectOptions(@Param("keyword") String keyword,
                               @Param("buildingId") Long buildingId);

    @Select("SELECT * FROM dorm_room WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    DormRoom selectByIdForUpdate(@Param("id") Long id);
}
