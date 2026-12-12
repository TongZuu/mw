package com.example.mdb.repositories;

import com.example.mdb.repositories.models.PartnerClientDO;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Creates the tables from .database/partner_client.sql and checks the entity matches them. */
@DataJpaTest(properties = {
        "spring.sql.init.schema-locations=file:.database/partner_client.sql",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class PartnerClientRepositoryTest {

    @Autowired
    private PartnerClientRepository partnerClientRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void loadsPartnerWithPermissionsAndCallbacks() {
        partnerClientRepository.save(PartnerClientDO.builder()
                .clientId("client-pa")
                .partnerCode("PA")
                .apiKeyEnc("encrypted")
                .active(true)
                .permissions(Set.of("claim:create", "policy:read"))
                .callbackUrls(Map.of("CLAIM_STATUS", "https://pa.example.com/claim-status"))
                .build());
        entityManager.flush();
        entityManager.clear();

        PartnerClientDO found = partnerClientRepository.findWithDetailsByClientId("client-pa").orElseThrow();

        assertThat(found.getPartnerCode()).isEqualTo("PA");
        assertThat(found.isActive()).isTrue();
        assertThat(found.getPermissions()).containsExactlyInAnyOrder("claim:create", "policy:read");
        assertThat(found.getCallbackUrls()).containsEntry("CLAIM_STATUS", "https://pa.example.com/claim-status");
    }

    @Test
    void returnsEmptyForUnknownClient() {
        assertThat(partnerClientRepository.findWithDetailsByClientId("unknown")).isEmpty();
    }
}
