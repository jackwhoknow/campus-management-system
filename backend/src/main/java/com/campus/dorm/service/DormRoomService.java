package com.campus.dorm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.dorm.entity.DormAssignment;
import com.campus.dorm.entity.DormRoom;
import com.campus.dorm.mapper.DormAssignmentMapper;
import com.campus.dorm.mapper.DormRoomMapper;
import com.campus.dorm.vo.RoomVO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DormRoomService extends ServiceImpl<DormRoomMapper, DormRoom> {

    private final DormAssignmentMapper assignmentMapper;

    public DormRoomService(DormAssignmentMapper assignmentMapper) {
        this.assignmentMapper = assignmentMapper;
    }

    public PageResult<RoomVO> page(long page, long size, String keyword, Long buildingId) {
        IPage<RoomVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, buildingId);
        return PageResult.of(result);
    }

    public List<RoomVO> options(String keyword, Long buildingId) {
        return baseMapper.selectOptions(keyword, buildingId);
    }

    public void create(DormRoom room) {
        if (room.getStatus() == null) {
            room.setStatus(1);
        }
        if (room.getCapacity() == null) {
            room.setCapacity(4);
        }
        save(room);
    }

    public void update(Long id, DormRoom room) {
        DormRoom existing = getById(id);
        if (existing == null) {
            throw new BizException("房间不存在");
        }
        room.setId(id);
        room.setVersion(existing.getVersion());
        updateById(room);
    }

    public void delete(Long id) {
        Long used = assignmentMapper.selectCount(
                new LambdaQueryWrapper<DormAssignment>().eq(DormAssignment::getRoomId, id));
        if (used != null && used > 0) {
            throw new BizException("该房间已有住宿记录，请先删除住宿分配");
        }
        removeById(id);
    }
}
