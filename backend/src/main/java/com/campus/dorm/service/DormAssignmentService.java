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
import com.campus.dorm.vo.AssignmentVO;
import org.springframework.stereotype.Service;

@Service
public class DormAssignmentService extends ServiceImpl<DormAssignmentMapper, DormAssignment> {

    private final DormRoomMapper roomMapper;

    public DormAssignmentService(DormRoomMapper roomMapper) {
        this.roomMapper = roomMapper;
    }

    public PageResult<AssignmentVO> page(long page, long size, String keyword, Long buildingId) {
        IPage<AssignmentVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, buildingId);
        return PageResult.of(result);
    }

    public void create(DormAssignment assignment) {
        DormRoom room = roomMapper.selectById(assignment.getRoomId());
        if (room == null) {
            throw new BizException("房间不存在");
        }
        Long selected = count(new LambdaQueryWrapper<DormAssignment>()
                .eq(DormAssignment::getRoomId, assignment.getRoomId())
                .eq(DormAssignment::getStatus, 1));
        int capacity = room.getCapacity() == null ? 0 : room.getCapacity();
        if (selected != null && selected >= capacity) {
            throw new BizException("该房间已满员");
        }
        Long living = count(new LambdaQueryWrapper<DormAssignment>()
                .eq(DormAssignment::getStudentId, assignment.getStudentId())
                .eq(DormAssignment::getStatus, 1));
        if (living != null && living > 0) {
            throw new BizException("该学生已有住宿记录");
        }
        if (assignment.getStatus() == null) {
            assignment.setStatus(1);
        }
        save(assignment);
    }

    public void update(Long id, DormAssignment assignment) {
        DormAssignment existing = getById(id);
        if (existing == null) {
            throw new BizException("住宿记录不存在");
        }
        assignment.setId(id);
        assignment.setVersion(existing.getVersion());
        updateById(assignment);
    }
}
