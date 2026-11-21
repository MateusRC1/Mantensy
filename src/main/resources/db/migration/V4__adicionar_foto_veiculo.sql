ALTER TABLE veiculo
    ADD COLUMN foto_arquivo VARCHAR(255);

ALTER TABLE veiculo
    ADD CONSTRAINT uk_veiculo_foto_arquivo UNIQUE (foto_arquivo);
