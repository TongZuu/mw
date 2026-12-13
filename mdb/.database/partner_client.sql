-- Partner tables for multi-partner support.
-- Generic SQL. On Oracle before 23ai, use NUMBER(1) instead of BOOLEAN for "active".
--
-- Only what changes without a release lives here: whether a partner is active (the emergency switch),
-- its api_key and its callback URLs. Its permissions and rules are in mclaim's config (partner.clients),
-- because changing them is a reviewed change.

CREATE TABLE partner_client (
  client_id     VARCHAR(100) PRIMARY KEY,   -- Auth0 client id (azp)
  partner_code  VARCHAR(20)  NOT NULL,      -- e.g. 'PA'; a label for logs, no code decides anything by it
  api_key_enc   VARCHAR(500),               -- AES-GCM, base64(iv || ciphertext); never plain text
  active        BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE partner_callback (
  client_id     VARCHAR(100) NOT NULL REFERENCES partner_client (client_id),
  business_type VARCHAR(50)  NOT NULL,      -- must match mclaim's BusinessType enum, e.g. 'CLAIM_STATUS'
  callback_url  VARCHAR(500) NOT NULL,
  PRIMARY KEY (client_id, business_type)
);

-- Example partner (use the CRUD API instead, so the api_key is encrypted):
-- INSERT INTO partner_client (client_id, partner_code, api_key_enc, active) VALUES ('auth0-client-id-of-pa', 'PA', '<encrypted>', TRUE);
-- INSERT INTO partner_callback (client_id, business_type, callback_url) VALUES ('auth0-client-id-of-pa', 'CLAIM_STATUS', 'https://pa.example.com/claim-status');
