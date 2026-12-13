package com.example.mdb.repositories;

import com.example.mdb.repositories.models.PartnerClientDO;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PartnerClientRepository extends JpaRepository<PartnerClientDO, String> {

    /** Loads the partner with its permissions and callback URLs in one query. */
    @EntityGraph(attributePaths = {"permissions", "callbackUrls", "flows"})
    Optional<PartnerClientDO> findWithDetailsByClientId(String clientId);

    /** All partners with their permissions and callback URLs, without one extra query per partner. */
    @EntityGraph(attributePaths = {"permissions", "callbackUrls", "flows"})
    @Query("SELECT c FROM PartnerClientDO c ORDER BY c.clientId")
    List<PartnerClientDO> findAllWithDetails();
}
