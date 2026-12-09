package com.campus.dorm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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
import com.campus.student.entity.StuStudent;
import com.campus.student.mapper.StuStudentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;

@Service
public class DormAssignmentService extends ServiceImpl<DormAssignmentMapper, DormAssignment> {

    private final DormRoomMapper roomMapper;
    private final StuStudentMapper studentMapper;

    public DormAssignmentService(DormRoomMapper roomMapper, StuStudentMapper studentMapper) {
        this.roomMapper = roomMapper;
        this.studentMapper = studentMapper;
    }

    public PageResult<AssignmentVO> page(long page, long size, String keyword, Long buildingId) {
        IPage<AssignmentVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, buildingId);
        return PageResult.of(result);
    }

    @Transactional
    public void create(DormAssignment assignment) {
        DormRoom room = validateTarget(assignment);
        checkStudent(assignment.getStudentId());
        checkCapacity(room, null);
        checkDuplicateStudent(assignment.getStudentId(), null);
        assignment.setBedNo(normalizeBedNo(assignment.getBedNo()));
        checkBedNo(assignment.getRoomId(), assignment.getBedNo(), null);
        if (assignment.getStatus() == null) {
            assignment.setStatus(1);
        }
        if (assignment.getCheckInDate() == null) {
            assignment.setCheckInDate(LocalDate.now());
        }
        save(assignment);
    }

    @Transactional
    public void update(Long id, DormAssignment assignment) {
        DormAssignment existing = getById(id);
        if (existing == null) {
            throw new BizException("住宿记录不存在");
        }
        DormRoom room = validateTarget(assignment);
        checkStudent(assignment.getStudentId());
        checkCapacity(room, id);
        checkDuplicateStudent(assignment.getStudentId(), id);
        assignment.setBedNo(normalizeBedNo(assignment.getBedNo()));
        checkBedNo(assignment.getRoomId(), assignment.getBedNo(), id);
        assignment.setId(id);
        assignment.setVersion(existing.getVersion());
        LambdaUpdateWrapper<DormAssignment> wrapper = new LambdaUpdateWrapper<DormAssignment>()
                .eq(DormAssignment::getId, id);
        if (assignment.getBedNo() == null) {
            wrapper.set(DormAssignment::getBedNo, null);
        }
        if (!update(assignment, wrapper)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    @Transactional
    public void checkout(Long id) {
        DormAssignment existing = getById(id);
        if (existing == null) {
            throw new BizException("住宿记录不存在");
        }
        if (existing.getStatus() != null && existing.getStatus() == 0) {
            throw new BizException("该学生已退宿");
        }
        existing.setStatus(0);
        // 释放床位，避免唯一键阻塞后续入住
        if (!update(existing, new LambdaUpdateWrapper<DormAssignment>()
                .eq(DormAssignment::getId, id)
                .set(DormAssignment::getBedNo, null))) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    private DormRoom validateTarget(DormAssignment assignment) {
        if (assignment.getRoomId() == null) {
            throw new BizException("请选择房间");
        }
        DormRoom room = roomMapper.selectByIdForUpdate(assignment.getRoomId());
        if (room == null) {
            throw new BizException("房间不存在");
        }
        if (room.getStatus() == null || room.getStatus() != 1) {
            throw new BizException("该房间当前不可用");
        }
        return room;
    }

    private void checkStudent(Long studentId) {
        if (studentId == null) {
            throw new BizException("请选择学生");
        }
        StuStudent student = studentMapper.selectByIdForUpdate(studentId);
        if (student == null) {
            throw new BizException("学生不存在");
        }
        if (student.getStatus() == null || student.getStatus() != 1) {
            throw new BizException("学生不在读，无法分配住宿");
        }
    }

    private void checkCapacity(DormRoom room, Long excludeId) {
        LambdaQueryWrapper<DormAssignment> wrapper = new LambdaQueryWrapper<DormAssignment>()
                .eq(DormAssignment::getRoomId, room.getId())
                .eq(DormAssignment::getStatus, 1);
        if (excludeId != null) {
            wrapper.ne(DormAssignment::getId, excludeId);
        }
        Long occupied = count(wrapper);
        int capacity = room.getCapacity() == null ? 0 : room.getCapacity();
        if (occupied != null && occupied >= capacity) {
            throw new BizException("该房间已满员");
        }
    }

    private void checkDuplicateStudent(Long studentId, Long excludeId) {
        LambdaQueryWrapper<DormAssignment> wrapper = new LambdaQueryWrapper<DormAssignment>()
                .eq(DormAssignment::getStudentId, studentId)
                .eq(DormAssignment::getStatus, 1);
        if (excludeId != null) {
            wrapper.ne(DormAssignment::getId, excludeId);
        }
        if (count(wrapper) > 0) {
            throw new BizException("该学生已有住宿记录");
        }
    }

    private void checkBedNo(Long roomId, String bedNo, Long excludeId) {
        if (!StringUtils.hasText(bedNo)) {
            return;
        }
        LambdaQueryWrapper<DormAssignment> wrapper = new LambdaQueryWrapper<DormAssignment>()
                .eq(DormAssignment::getRoomId, roomId)
                .eq(DormAssignment::getBedNo, bedNo);
        if (excludeId != null) {
            wrapper.ne(DormAssignment::getId, excludeId);
        }
        if (count(wrapper) > 0) {
            throw new BizException("该床位已被占用");
        }
    }

    private String normalizeBedNo(String bedNo) {
        return StringUtils.hasText(bedNo) ? bedNo.trim() : null;
    }
}
