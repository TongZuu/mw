package com.example.mdb.repositories.models;

import com.example.base.repository.model.BaseDO;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

/**
 * One partner client (an Auth0 client_id). Covers both partner tables:
 * partner_callback is an element collection of this entity.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "partner_client")
public class PartnerClientDO extends BaseDO {

    @Id
    @Column(name = "client_id", length = 100)
    private String clientId;

    @Column(name = "partner_code", nullable = false, length = 20)
    private String partnerCode;

    @Column(name = "api_key_enc", length = 500)
    private String apiKeyEnc;

    @Column(name = "active", nullable = false)
    private boolean active;

    /** business_type → callback_url */
    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "partner_callback", joinColumns = @JoinColumn(name = "client_id"))
    @MapKeyColumn(name = "business_type", length = 50)
    @Column(name = "callback_url", nullable = false, length = 500)
    private Map<String, String> callbackUrls = new HashMap<>();

    /** Check what other DOs return here (class name or table name) and do the same. */
    @Override
    public String getObjectName() {
        return "PartnerClientDO";
    }
}
