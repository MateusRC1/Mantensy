-- Normaliza somente o CHECK da coluna notificacao.status.
-- Bancos novos usam o nome definido na V1; bancos legados podem ter nome gerado pelo Hibernate.

DO $$
DECLARE
    numero_coluna_status SMALLINT;
    restricao RECORD;
BEGIN
    SELECT atributo.attnum
    INTO numero_coluna_status
    FROM pg_attribute atributo
    WHERE atributo.attrelid = 'notificacao'::regclass
      AND atributo.attname = 'status'
      AND NOT atributo.attisdropped;

    IF numero_coluna_status IS NULL THEN
        RAISE EXCEPTION 'A coluna notificacao.status não foi encontrada.';
    END IF;

    FOR restricao IN
        SELECT constraint_catalogo.conname
        FROM pg_constraint constraint_catalogo
        WHERE constraint_catalogo.conrelid = 'notificacao'::regclass
          AND constraint_catalogo.contype = 'c'
          AND constraint_catalogo.conkey = ARRAY[numero_coluna_status]::SMALLINT[]
    LOOP
        EXECUTE format(
            'ALTER TABLE notificacao DROP CONSTRAINT %I',
            restricao.conname
        );
    END LOOP;
END
$$;

ALTER TABLE notificacao
    ADD CONSTRAINT ck_notificacao_status CHECK (
        status IN ('PENDENTE', 'PROCESSANDO', 'ENVIADA', 'FALHA', 'CANCELADA')
    );
