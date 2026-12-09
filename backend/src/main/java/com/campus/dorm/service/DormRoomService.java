package com.campus.dorm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.dorm.entity.DormAssignment;
import com.campus.dorm.entity.DormBuilding;
import com.campus.dorm.entity.DormRoom;
import com.campus.dorm.mapper.DormAssignmentMapper;
import com.campus.dorm.mapper.DormBuildingMapper;
import com.campus.dorm.mapper.DormRoomMapper;
import com.campus.dorm.vo.RoomVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class DormRoomService extends ServiceImpl<DormRoomMapper, DormRoom> {

    private final DormAssignmentMapper assignmentMapper;
    private final DormBuildingMapper buildingMapper;

    public DormRoomService(DormAssignmentMapper assignmentMapper, DormBuildingMapper buildingMapper) {
        this.assignmentMapper = assignmentMapper;
        this.buildingMapper = buildingMapper;
    }

    public PageResult<RoomVO> page(long page, long size, String keyword, Long buildingId) {
        IPage<RoomVO> result = baseMapper.selectPageVO(new Page<>(page, size), keyword, buildingId);
        return PageResult.of(result);
    }

    public List<RoomVO> options(String keyword, Long buildingId) {
        return baseMapper.selectOptions(keyword, buildingId);
    }

    public void create(DormRoom room) {
        validate(room);
        checkRoomNo(room.getBuildingId(), room.getRoomNo(), null);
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
        validate(room);
        checkRoomNo(room.getBuildingId(), room.getRoomNo(), id);
        Long occupied = assignmentMapper.selectCount(new LambdaQueryWrapper<DormAssignment>()
                .eq(DormAssignment::getRoomId, id)
                .eq(DormAssignment::getStatus, 1));
        if (occupied != null && room.getCapacity() < occupied) {
            throw new BizException("房间容量不能小于当前在住人数");
        }
        room.setId(id);
        room.setVersion(existing.getVersion());
        if (!updateById(room)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    private void validate(DormRoom room) {
        if (room.getBuildingId() == null) {
            throw new BizException("请选择所属楼栋");
        }
        DormBuilding building = buildingMapper.selectById(room.getBuildingId());
        if (building == null) {
            throw new BizException("楼栋不存在");
        }
        if (!StringUtils.hasText(room.getRoomNo())) {
            throw new BizException("房间号不能为空");
        }
        if (room.getCapacity() == null) {
            room.setCapacity(4);
        }
        if (room.getCapacity() < 1) {
            throw new BizException("房间容量必须大于 0");
        }
        room.setRoomNo(room.getRoomNo().trim());
    }

    private void checkRoomNo(Long buildingId, String roomNo, Long excludeId) {
        LambdaQueryWrapper<DormRoom> wrapper = new LambdaQueryWrapper<DormRoom>()
                .eq(DormRoom::getBuildingId, buildingId)
                .eq(DormRoom::getRoomNo, roomNo);
        if (excludeId != null) {
            wrapper.ne(DormRoom::getId, excludeId);
        }
        if (count(wrapper) > 0) {
            throw new BizException("该楼栋下房间号已存在");
        }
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
