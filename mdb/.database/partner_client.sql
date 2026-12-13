-- Partner tables for multi-partner support.
-- Generic SQL. On Oracle before 23ai, use NUMBER(1) instead of BOOLEAN for "active".

-- Master list of permission codes. partner_permission can only use codes from here.
CREATE TABLE permission (
  code          VARCHAR(100) PRIMARY KEY,   -- e.g. 'claim:create'; must match mclaim's Permission constants
  description   VARCHAR(255)
);

CREATE TABLE partner_client (
  client_id     VARCHAR(100) PRIMARY KEY,   -- Auth0 client id (azp)
  partner_code  VARCHAR(20)  NOT NULL,      -- 'PA', 'PB'; must match mclaim's PartnerCode enum
  api_key_enc   VARCHAR(500),               -- AES-GCM, base64(iv || ciphertext); never plain text
  active        BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE partner_callback (
  client_id     VARCHAR(100) NOT NULL REFERENCES partner_client (client_id),
  business_type VARCHAR(50)  NOT NULL,      -- must match mclaim's BusinessType enum, e.g. 'CLAIM_STATUS'
  callback_url  VARCHAR(500) NOT NULL,
  PRIMARY KEY (client_id, business_type)
);

-- Which business-logic flow a partner uses for an API. No row for an API = the STANDARD flow.
-- Flow names are the names of mclaim's flow classes (e.g. 'STANDARD', 'WITH_DOCUMENT'), not partner names.
CREATE TABLE partner_flow (
  client_id     VARCHAR(100) NOT NULL REFERENCES partner_client (client_id),
  api           VARCHAR(50)  NOT NULL,      -- e.g. 'CLAIM'; must match mclaim's FlowApi constants
  flow          VARCHAR(50)  NOT NULL,      -- e.g. 'WITH_DOCUMENT'
  PRIMARY KEY (client_id, api)
);

CREATE TABLE partner_permission (
  client_id     VARCHAR(100) NOT NULL REFERENCES partner_client (client_id),
  permission    VARCHAR(100) NOT NULL REFERENCES permission (code),
  PRIMARY KEY (client_id, permission)
);

-- Permission codes used by mclaim today. Add a row for each new code in mclaim's Permission class.
INSERT INTO permission (code, description) VALUES ('claim:create', 'Create a claim');
INSERT INTO permission (code, description) VALUES ('policy:read', 'Read policy data');

-- Example partner (use the CRUD API instead, so the api_key is encrypted):
-- INSERT INTO partner_client (client_id, partner_code, api_key_enc, active) VALUES ('auth0-client-id-of-pa', 'PA', '<encrypted>', TRUE);
-- INSERT INTO partner_callback (client_id, business_type, callback_url) VALUES ('auth0-client-id-of-pa', 'CLAIM_STATUS', 'https://pa.example.com/claim-status');
-- INSERT INTO partner_permission (client_id, permission) VALUES ('auth0-client-id-of-pa', 'claim:create');
