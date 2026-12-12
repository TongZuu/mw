package com.example.mclaim.service.claim;

import com.example.mclaim.constant.PartnerCode;
import com.example.mclaim.error.PartnerNotSupportedException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PartnerClaimServiceRegistryTest {

    @Test
    void routesEachPartnerToItsService() {
        PartnerClaimServiceRegistry registry =
                new PartnerClaimServiceRegistry(List.of(new PaClaimService(), new PbClaimService()));

        assertThat(registry.get(PartnerCode.PA)).isInstanceOf(PaClaimService.class);
        assertThat(registry.get(PartnerCode.PB)).isInstanceOf(PbClaimService.class);
    }

    @Test
    void throwsWhenPartnerHasNoService() {
        PartnerClaimServiceRegistry registry = new PartnerClaimServiceRegistry(List.of(new PaClaimService()));

        assertThatThrownBy(() -> registry.get(PartnerCode.PB))
                .isInstanceOf(PartnerNotSupportedException.class)
                .hasMessageContaining("PB");
    }

    @Test
    void refusesTwoServicesForOnePartner() {
        assertThatThrownBy(() -> new PartnerClaimServiceRegistry(List.of(new PaClaimService(), new PaClaimService())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PA");
    }
}
