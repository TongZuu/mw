package com.example.mdb.repositories;

import com.example.mdb.repositories.models.PartnerClientDO;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Creates the tables from .database/partner_client.sql and checks the entities match them. */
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
    void loadsPartnerWithCallbacks() {
        savePartner("client-pa");

        PartnerClientDO found = partnerClientRepository.findWithDetailsByClientId("client-pa").orElseThrow();

        assertThat(found.getPartnerCode()).isEqualTo("PA");
        assertThat(found.isActive()).isTrue();
        assertThat(found.getCallbackUrls()).containsEntry("CLAIM_STATUS", "https://pa.example.com/claim-status");
    }

    @Test
    void returnsEmptyForUnknownClient() {
        assertThat(partnerClientRepository.findWithDetailsByClientId("unknown")).isEmpty();
    }

    @Test
    void listsAllPartnersOncePerPartner() {
        savePartner("client-pa");
        savePartner("client-pb");

        assertThat(partnerClientRepository.findAllWithDetails())
                .extracting(PartnerClientDO::getClientId)
                .containsExactly("client-pa", "client-pb");
    }

    @Test
    void deletingPartnerAlsoDeletesItsCallbacks() {
        savePartner("client-pa");

        partnerClientRepository.delete(partnerClientRepository.findWithDetailsByClientId("client-pa").orElseThrow());
        entityManager.flush();

        assertThat(entityManager.createNativeQuery("SELECT COUNT(*) FROM partner_callback").getSingleResult())
                .isEqualTo(0L);
    }

    private void savePartner(String clientId) {
        partnerClientRepository.save(PartnerClientDO.builder()
                .clientId(clientId)
                .partnerCode("PA")
                .apiKeyEnc("encrypted")
                .active(true)
                .callbackUrls(Map.of("CLAIM_STATUS", "https://pa.example.com/claim-status"))
                .build());
        entityManager.flush();
        entityManager.clear();
    }
}
