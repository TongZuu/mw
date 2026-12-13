package com.example.mdb.repositories;

import com.example.mdb.repositories.models.PartnerClientDO;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Creates the tables from .database/partner_client.sql (which also inserts the permission codes)
 * and checks the entities match them.
 */
@DataJpaTest(properties = {
        "spring.sql.init.schema-locations=file:.database/partner_client.sql",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class PartnerClientRepositoryTest {

    @Autowired
    private PartnerClientRepository partnerClientRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void loadsPartnerWithPermissionsAndCallbacks() {
        savePartner("client-pa", Set.of("claim:create", "policy:read"));

        PartnerClientDO found = partnerClientRepository.findWithDetailsByClientId("client-pa").orElseThrow();

        assertThat(found.getPartnerCode()).isEqualTo("PA");
        assertThat(found.isActive()).isTrue();
        assertThat(found.getPermissions()).containsExactlyInAnyOrder("claim:create", "policy:read");
        assertThat(found.getCallbackUrls()).containsEntry("CLAIM_STATUS", "https://pa.example.com/claim-status");
        assertThat(found.getFlows()).containsEntry("CLAIM", "WITH_DOCUMENT");
    }

    @Test
    void returnsEmptyForUnknownClient() {
        assertThat(partnerClientRepository.findWithDetailsByClientId("unknown")).isEmpty();
    }

    @Test
    void listsAllPartnersOncePerPartner() {
        savePartner("client-pa", Set.of("claim:create", "policy:read"));
        savePartner("client-pb", Set.of("claim:create"));

        assertThat(partnerClientRepository.findAllWithDetails())
                .extracting(PartnerClientDO::getClientId)
                .containsExactly("client-pa", "client-pb");
    }

    @Test
    void countsPartnersWithPermission() {
        savePartner("client-pa", Set.of("claim:create", "policy:read"));
        savePartner("client-pb", Set.of("claim:create"));

        assertThat(permissionRepository.countPartnersWithPermission("claim:create")).isEqualTo(2);
        assertThat(permissionRepository.countPartnersWithPermission("policy:read")).isEqualTo(1);
    }

    @Test
    void deletingPartnerAlsoDeletesItsPermissionsCallbacksAndFlows() {
        savePartner("client-pa", Set.of("claim:create"));

        partnerClientRepository.delete(partnerClientRepository.findWithDetailsByClientId("client-pa").orElseThrow());
        entityManager.flush();

        assertThat(permissionRepository.countPartnersWithPermission("claim:create")).isZero();
        assertThat(entityManager.createNativeQuery("SELECT COUNT(*) FROM partner_callback").getSingleResult())
                .isEqualTo(0L);
        assertThat(entityManager.createNativeQuery("SELECT COUNT(*) FROM partner_flow").getSingleResult())
                .isEqualTo(0L);
    }

    private void savePartner(String clientId, Set<String> permissions) {
        partnerClientRepository.save(PartnerClientDO.builder()
                .clientId(clientId)
                .partnerCode("PA")
                .apiKeyEnc("encrypted")
                .active(true)
                .permissions(permissions)
                .callbackUrls(Map.of("CLAIM_STATUS", "https://pa.example.com/claim-status"))
                .flows(Map.of("CLAIM", "WITH_DOCUMENT"))
                .build());
        entityManager.flush();
        entityManager.clear();
    }
}
