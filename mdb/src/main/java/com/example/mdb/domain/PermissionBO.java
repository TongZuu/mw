package com.example.mdb.domain;

import com.example.base.domain.AbstractBO;
import com.example.mdb.repositories.models.PermissionDO;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Input and output of the permission API. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PermissionBO extends AbstractBO<PermissionDO> {

    private String code;
    private String description;

    @Override
    public void populateFromDO(PermissionDO baseDO) {
        super.populateFromDO(baseDO);
        this.setCode(baseDO.getCode());
        this.setDescription(baseDO.getDescription());
    }
}
