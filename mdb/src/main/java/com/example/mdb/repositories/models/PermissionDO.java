package com.example.mdb.repositories.models;

import com.example.base.repository.model.BaseDO;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One permission code that partners can be given, e.g. "claim:create". */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "permission")
public class PermissionDO extends BaseDO {

    @Id
    @Column(name = "code", length = 100)
    private String code;

    @Column(name = "description")
    private String description;

    /** Check what other DOs return here (class name or table name) and do the same. */
    @Override
    public String getObjectName() {
        return "PermissionDO";
    }
}
