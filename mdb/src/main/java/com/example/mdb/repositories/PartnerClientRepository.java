package com.example.mdb.repositories;

import com.example.mdb.repositories.models.PartnerClient;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PartnerClientRepository extends JpaRepository<PartnerClient, String> {

    /** Loads the partner with its permissions and callback URLs in one query. */
    @EntityGraph(attributePaths = {"permissions", "callbackUrls"})
    Optional<PartnerClient> findWithDetailsByClientId(String clientId);
}
