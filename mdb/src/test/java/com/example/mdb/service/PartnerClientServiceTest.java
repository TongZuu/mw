package com.example.mdb.service;

import com.example.mdb.domain.PartnerClientBO;
import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import com.example.mdb.repositories.PartnerClientRepository;
import com.example.mdb.repositories.models.PartnerClientDO;
import com.example.mdb.util.ApiKeyCipher;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class PartnerClientServiceTest {

    private final PartnerClientRepository partnerClientRepository = mock(PartnerClientRepository.class);
    private final ApiKeyCipher apiKeyCipher = mock(ApiKeyCipher.class);
    private final PartnerClientService service = new PartnerClientService(partnerClientRepository, apiKeyCipher);

    @Test
    void createEncryptsApiKeyAndDefaultsToActive() throws Exception {
        given(apiKeyCipher.encrypt("plain-key")).willReturn("encrypted-key");
        given(partnerClientRepository.save(any())).willAnswer(call -> call.getArgument(0));

        PartnerClientBO created = service.createPartnerClient(input("client-pa", "PA", "plain-key",
                Map.of("CLAIM_STATUS", "https://pa.example.com/cb")));

        assertThat(created.getApiKeyEnc()).isEqualTo("encrypted-key");
        assertThat(created.getApiKey()).isNull();
        assertThat(created.getActive()).isTrue();
        assertThat(created.getCallbackUrls()).containsEntry("CLAIM_STATUS", "https://pa.example.com/cb");
    }

    @Test
    void createRefusesExistingClientId() {
        given(partnerClientRepository.existsById("client-pa")).willReturn(true);

        assertThatThrownBy(() -> service.createPartnerClient(input("client-pa", "PA", null, null)))
                .isInstanceOf(ResultException.class)
                .hasMessageContaining("already exists");
        verify(partnerClientRepository, never()).save(any());
    }

    @Test
    void createRefusesCallbackUrlThatIsNotHttp() {
        assertThatThrownBy(() -> service.createPartnerClient(
                input("client-pa", "PA", null, Map.of("CLAIM_STATUS", "file:///etc/passwd"))))
                .isInstanceOf(ResultException.class)
                .hasMessageContaining("CLAIM_STATUS");
    }

    @Test
    void updateChangesOnlyFieldsThatAreSent() throws Exception {
        given(partnerClientRepository.findWithDetailsByClientId("client-pa")).willReturn(Optional.of(storedPartner()));
        PartnerClientBO change = new PartnerClientBO();
        change.setClientId("client-pa");
        change.setCallbackUrls(Map.of("CLAIM_STATUS", "https://pa.example.com/new"));

        PartnerClientBO updated = service.updatePartnerClient(change);

        assertThat(updated.getCallbackUrls()).containsExactly(Map.entry("CLAIM_STATUS", "https://pa.example.com/new"));
        assertThat(updated.getApiKeyEnc()).isEqualTo("old-encrypted");
        assertThat(updated.getActive()).isTrue();
        assertThat(updated.getPartnerCode()).isEqualTo("PA");
        verify(apiKeyCipher, never()).encrypt(any());
    }

    @Test
    void updateCanDeactivateAndReplaceApiKey() throws Exception {
        given(partnerClientRepository.findWithDetailsByClientId("client-pa")).willReturn(Optional.of(storedPartner()));
        given(apiKeyCipher.encrypt("new-key")).willReturn("new-encrypted");
        PartnerClientBO change = new PartnerClientBO();
        change.setClientId("client-pa");
        change.setActive(false);
        change.setApiKey("new-key");

        PartnerClientBO updated = service.updatePartnerClient(change);

        assertThat(updated.getActive()).isFalse();
        assertThat(updated.getApiKeyEnc()).isEqualTo("new-encrypted");
    }

    @Test
    void updateAndDeleteThrowNotFoundForUnknownClient() {
        given(partnerClientRepository.findWithDetailsByClientId("unknown")).willReturn(Optional.empty());
        PartnerClientBO unknown = new PartnerClientBO();
        unknown.setClientId("unknown");

        assertThatThrownBy(() -> service.updatePartnerClient(unknown)).isInstanceOf(ErrorNotFoundException.class);
        assertThatThrownBy(() -> service.deletePartnerClient(unknown)).isInstanceOf(ErrorNotFoundException.class);
    }

    @Test
    void requiresClientId() {
        assertThatThrownBy(() -> service.getPartnerClient(new PartnerClientBO()))
                .isInstanceOf(ResultException.class)
                .hasMessageContaining("clientId");
    }

    private static PartnerClientDO storedPartner() {
        return PartnerClientDO.builder()
                .clientId("client-pa")
                .partnerCode("PA")
                .apiKeyEnc("old-encrypted")
                .active(true)
                .callbackUrls(new HashMap<>(Map.of("CLAIM_STATUS", "https://pa.example.com/cb")))
                .build();
    }

    private static PartnerClientBO input(String clientId, String partnerCode, String apiKey,
                                         Map<String, String> callbackUrls) {
        PartnerClientBO input = new PartnerClientBO();
        input.setClientId(clientId);
        input.setPartnerCode(partnerCode);
        input.setApiKey(apiKey);
        input.setCallbackUrls(callbackUrls);
        return input;
    }
}
