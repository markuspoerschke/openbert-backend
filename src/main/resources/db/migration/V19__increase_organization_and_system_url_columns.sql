DROP INDEX oparl_resolved_organization_search_trgm_idx;

ALTER TABLE oparl_resolved_organization
    DROP COLUMN searchable_text;

ALTER TABLE oparl_raw_organization
    ALTER COLUMN website TYPE VARCHAR(1024);

ALTER TABLE oparl_resolved_organization
    ALTER COLUMN website TYPE VARCHAR(1024);

ALTER TABLE oparl_raw_system
    ALTER COLUMN license TYPE VARCHAR(1024),
    ALTER COLUMN website TYPE VARCHAR(1024),
    ALTER COLUMN vendor TYPE VARCHAR(1024),
    ALTER COLUMN product TYPE VARCHAR(1024);

ALTER TABLE oparl_resolved_system
    ALTER COLUMN license TYPE VARCHAR(1024),
    ALTER COLUMN website TYPE VARCHAR(1024),
    ALTER COLUMN vendor TYPE VARCHAR(1024),
    ALTER COLUMN product TYPE VARCHAR(1024);

ALTER TABLE oparl_resolved_organization
    ADD COLUMN searchable_text text GENERATED ALWAYS AS (
        lower(oparl_search_text(
            name, short_name, oparl_search_text(VARIADIC post), organization_type, classification, website,
            license, oparl_search_text(VARIADIC keyword), web, url
        ))
    ) STORED;

CREATE INDEX oparl_resolved_organization_search_trgm_idx
    ON oparl_resolved_organization USING gin (searchable_text gin_trgm_ops)
    WHERE NOT deleted;