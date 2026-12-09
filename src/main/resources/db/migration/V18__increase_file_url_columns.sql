DROP INDEX oparl_resolved_file_search_trgm_idx;

ALTER TABLE oparl_resolved_file
    DROP COLUMN searchable_text;

ALTER TABLE oparl_raw_file
    ALTER COLUMN access_url TYPE VARCHAR(1024),
    ALTER COLUMN download_url TYPE VARCHAR(1024),
    ALTER COLUMN external_service_url TYPE VARCHAR(1024),
    ALTER COLUMN file_license TYPE VARCHAR(1024);

ALTER TABLE oparl_resolved_file
    ALTER COLUMN access_url TYPE VARCHAR(1024),
    ALTER COLUMN download_url TYPE VARCHAR(1024),
    ALTER COLUMN external_service_url TYPE VARCHAR(1024),
    ALTER COLUMN file_license TYPE VARCHAR(1024);

ALTER TABLE oparl_resolved_file
    ADD COLUMN searchable_text text GENERATED ALWAYS AS (
        lower(oparl_search_text(
            name, file_name, mime_type, text, access_url, download_url, external_service_url, file_license,
            license, oparl_search_text(VARIADIC keyword), web, url
        ))
    ) STORED;

CREATE INDEX oparl_resolved_file_search_trgm_idx
    ON oparl_resolved_file USING gin (searchable_text gin_trgm_ops)
    WHERE NOT deleted;