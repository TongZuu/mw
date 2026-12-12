package com.example.mdb.repositories;

import com.example.mdb.repositories.models.PermissionDO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PermissionRepository extends JpaRepository<PermissionDO, String> {

    /** How many partners have this permission. */
    @Query("SELECT COUNT(c) FROM PartnerClientDO c JOIN c.permissions p WHERE p = :code")
    long countPartnersWithPermission(@Param("code") String code);
}
