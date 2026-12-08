ALTER TABLE internacao ADD COLUMN paciente_ativo_id BIGINT
    GENERATED ALWAYS AS (CASE WHEN data_alta_efetiva IS NULL THEN paciente_id ELSE NULL END);

ALTER TABLE internacao ADD CONSTRAINT uk_internacao_paciente_ativo UNIQUE (paciente_ativo_id);
