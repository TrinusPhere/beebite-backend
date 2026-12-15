-- V24__fiscal_nfce_focus_nfe.sql
-- Estrutura fiscal para emissão de NFC-e (Modelo 65) via Gateway Fiscal (Focus NFe / SEFAZ-MA)

CREATE TABLE IF NOT EXISTS store_fiscal_config (
    id                 UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id           UUID         NOT NULL UNIQUE REFERENCES store(id) ON DELETE CASCADE,
    provider           VARCHAR(30)  NOT NULL DEFAULT 'FOCUS_NFE',
    environment        VARCHAR(20)  NOT NULL DEFAULT 'HOMOLOGACAO',
    api_token          TEXT,
    cnpj               VARCHAR(20),
    legal_name         VARCHAR(200),
    trade_name         VARCHAR(200),
    state_registration VARCHAR(30),
    tax_regime         SMALLINT     NOT NULL DEFAULT 1,
    street             VARCHAR(200),
    street_number      VARCHAR(30),
    complement         VARCHAR(120),
    neighborhood       VARCHAR(120),
    city_name          VARCHAR(120) DEFAULT 'São Luís',
    city_ibge_code     VARCHAR(10)  DEFAULT '2111300',
    state_uf           VARCHAR(2)   DEFAULT 'MA',
    zip_code           VARCHAR(15),
    nfce_serie         INTEGER      NOT NULL DEFAULT 1,
    nfce_next_number   INTEGER      NOT NULL DEFAULT 1,
    csc_id             VARCHAR(20),
    csc_token          VARCHAR(120),
    default_ncm        VARCHAR(10)  DEFAULT '21069090',
    default_cfop       VARCHAR(10)  DEFAULT '5102',
    default_csosn      VARCHAR(10)  DEFAULT '102',
    created_at         TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at         TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_store_fiscal_config_store_id ON store_fiscal_config(store_id);

ALTER TABLE product
    ADD COLUMN IF NOT EXISTS ncm         VARCHAR(10),
    ADD COLUMN IF NOT EXISTS cfop        VARCHAR(10),
    ADD COLUMN IF NOT EXISTS csosn       VARCHAR(10),
    ADD COLUMN IF NOT EXISTS cest        VARCHAR(10),
    ADD COLUMN IF NOT EXISTS origin_code VARCHAR(2) DEFAULT '0';

CREATE TABLE IF NOT EXISTS fiscal_document (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id          UUID         NOT NULL REFERENCES store(id) ON DELETE CASCADE,
    order_id          UUID         NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    provider          VARCHAR(30)  NOT NULL DEFAULT 'FOCUS_NFE',
    reference_code    VARCHAR(120) NOT NULL UNIQUE,
    model             VARCHAR(5)   NOT NULL DEFAULT '65',
    environment       VARCHAR(20)  NOT NULL DEFAULT 'HOMOLOGACAO',
    serie             INTEGER,
    number            INTEGER,
    access_key        VARCHAR(60),
    protocol          VARCHAR(60),
    status            VARCHAR(30)  NOT NULL,
    sefaz_status_code VARCHAR(20),
    sefaz_message     TEXT,
    danfe_url         TEXT,
    xml_url           TEXT,
    qrcode_url        TEXT,
    customer_cpf      VARCHAR(20),
    issued_at         TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at        TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_fiscal_document_order_id ON fiscal_document(order_id);
CREATE INDEX IF NOT EXISTS idx_fiscal_document_store_id ON fiscal_document(store_id);
