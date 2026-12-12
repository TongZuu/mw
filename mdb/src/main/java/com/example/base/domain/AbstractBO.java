package com.example.base.domain;

import com.example.base.repository.model.BaseDO;
import org.springframework.beans.BeanUtils;

/**
 * STAND-IN for AbstractBO from the shared base library. Do not copy.
 * Package and behaviour are guessed: populateFromDO is assumed to copy properties with the same name.
 */
public abstract class AbstractBO<T extends BaseDO> {

    public void populateFromDO(T baseDO) {
        BeanUtils.copyProperties(baseDO, this);
    }
}
