package com.campus.dorm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.common.PageResult;
import com.campus.dorm.entity.DormBuilding;
import com.campus.dorm.entity.DormRoom;
import com.campus.dorm.mapper.DormBuildingMapper;
import com.campus.dorm.mapper.DormRoomMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class DormBuildingService extends ServiceImpl<DormBuildingMapper, DormBuilding> {

    private final DormRoomMapper roomMapper;

    public DormBuildingService(DormRoomMapper roomMapper) {
        this.roomMapper = roomMapper;
    }

    public PageResult<DormBuilding> page(long page, long size, String keyword) {
        LambdaQueryWrapper<DormBuilding> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(DormBuilding::getName, keyword).or().like(DormBuilding::getCode, keyword));
        }
        wrapper.orderByAsc(DormBuilding::getId);
        IPage<DormBuilding> result = page(new Page<>(page, size), wrapper);
        return PageResult.of(result);
    }

    public List<DormBuilding> listAll() {
        return lambdaQuery().orderByAsc(DormBuilding::getId).list();
    }

    public void create(DormBuilding building) {
        validate(building);
        checkCode(building.getCode(), null);
        if (building.getFloors() == null || building.getFloors() < 1) {
            building.setFloors(1);
        }
        save(building);
    }

    public void update(Long id, DormBuilding building) {
        DormBuilding existing = getById(id);
        if (existing == null) {
            throw new BizException("楼栋不存在");
        }
        validate(building);
        checkCode(building.getCode(), id);
        building.setId(id);
        building.setVersion(existing.getVersion());
        if (!updateById(building)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    private void validate(DormBuilding building) {
        if (!StringUtils.hasText(building.getCode())) {
            throw new BizException("楼栋编号不能为空");
        }
        if (!StringUtils.hasText(building.getName())) {
            throw new BizException("楼栋名称不能为空");
        }
        building.setCode(building.getCode().trim());
        building.setName(building.getName().trim());
    }

    private void checkCode(String code, Long excludeId) {
        LambdaQueryWrapper<DormBuilding> wrapper = new LambdaQueryWrapper<DormBuilding>()
                .eq(DormBuilding::getCode, code);
        if (excludeId != null) {
            wrapper.ne(DormBuilding::getId, excludeId);
        }
        if (count(wrapper) > 0) {
            throw new BizException("楼栋编号已存在");
        }
    }

    public void delete(Long id) {
        Long rooms = roomMapper.selectCount(new LambdaQueryWrapper<DormRoom>().eq(DormRoom::getBuildingId, id));
        if (rooms != null && rooms > 0) {
            throw new BizException("该楼栋下存在房间，请先删除房间");
        }
        removeById(id);
    }
}
