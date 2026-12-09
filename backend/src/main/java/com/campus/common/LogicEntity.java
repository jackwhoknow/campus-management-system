package com.campus.common;

import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 需要逻辑删除的核心主数据/资源表实体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public abstract class LogicEntity extends BaseEntity {

    @TableLogic(value = "0", delval = "1")
    private Integer deleted;
}
