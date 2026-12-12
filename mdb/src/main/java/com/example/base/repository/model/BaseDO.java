package com.example.base.repository.model;

import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Transient;

/** STAND-IN for BaseDO from the shared base library, as seen in the decompiled class. Do not copy. */
@MappedSuperclass
public abstract class BaseDO {

    @Transient
    private BaseDO parentObject;

    public abstract String getObjectName();

    public BaseDO getParentObject() {
        return parentObject;
    }

    public void setParentObject(BaseDO parentObject) {
        this.parentObject = parentObject;
    }
}
