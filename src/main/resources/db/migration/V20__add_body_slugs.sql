CREATE TABLE oparl_enriched_body
(
    id   UUID NOT NULL,
    slug TEXT,
    CONSTRAINT pk_oparl_enriched_body PRIMARY KEY (id),
    CONSTRAINT fk_oparl_enriched_body_raw FOREIGN KEY (id) REFERENCES oparl_raw_body (id)
);

ALTER TABLE oparl_resolved_body
    ADD COLUMN slug TEXT;

UPDATE oparl_resolved_body
SET slug = id::TEXT;

ALTER TABLE oparl_resolved_body
    ALTER COLUMN slug SET NOT NULL,
    ADD CONSTRAINT uq_oparl_resolved_body_system_slug UNIQUE (system_id, slug);

INSERT INTO enrich_target
    (id, raw_entity_id, entity_type, created_at, modified_at, reference_count)
SELECT gen_random_uuid(), id, 'BODY', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 1
FROM oparl_raw_body
ON CONFLICT (raw_entity_id, entity_type) DO UPDATE
SET reference_count = enrich_target.reference_count + 1,
    modified_at = EXCLUDED.modified_at,
    scheduled_at = NULL;
