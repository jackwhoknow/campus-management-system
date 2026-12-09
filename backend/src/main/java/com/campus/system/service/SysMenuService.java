package com.campus.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.common.BizException;
import com.campus.system.entity.SysMenu;
import com.campus.system.entity.SysRoleMenu;
import com.campus.system.mapper.SysMenuMapper;
import com.campus.system.mapper.SysRoleMenuMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SysMenuService extends ServiceImpl<SysMenuMapper, SysMenu> {

    private final SysRoleMenuMapper roleMenuMapper;

    public SysMenuService(SysRoleMenuMapper roleMenuMapper) {
        this.roleMenuMapper = roleMenuMapper;
    }

    public List<SysMenu> listTree() {
        List<SysMenu> all = lambdaQuery()
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId)
                .list();
        return buildTree(all);
    }

    public static List<SysMenu> buildTree(List<SysMenu> all) {
        Map<Long, SysMenu> index = new LinkedHashMap<>();
        all.forEach(m -> {
            m.setChildren(new ArrayList<>());
            index.put(m.getId(), m);
        });
        List<SysMenu> roots = new ArrayList<>();
        for (SysMenu menu : all) {
            SysMenu parent = index.get(menu.getParentId());
            if (parent == null || menu.getParentId() == null || menu.getParentId() == 0) {
                roots.add(menu);
            } else {
                parent.getChildren().add(menu);
            }
        }
        roots.sort(Comparator.comparing(SysMenu::getSort).thenComparing(SysMenu::getId));
        return roots;
    }

    public void create(SysMenu menu) {
        if (menu.getParentId() == null) {
            menu.setParentId(0L);
        }
        save(menu);
    }

    public void update(SysMenu menu) {
        if (menu.getId() == null) {
            throw new BizException("缺少菜单 ID");
        }
        if (menu.getId().equals(menu.getParentId())) {
            throw new BizException("上级菜单不能是自身");
        }
        SysMenu existing = getById(menu.getId());
        if (existing == null) {
            throw new BizException("菜单不存在");
        }
        menu.setVersion(existing.getVersion());
        if (!updateById(menu)) {
            throw new BizException(409, "数据已被他人修改，请刷新后重试");
        }
    }

    public void delete(Long id) {
        long children = count(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id));
        if (children > 0) {
            throw new BizException("存在下级菜单，请先删除下级");
        }
        removeById(id);
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getMenuId, id));
    }
}
