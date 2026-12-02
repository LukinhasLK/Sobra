-- Gastos: compras parceladas e divisao de conta.
-- Parcelada: uma compra gera uma despesa por mes (despesa.compra_id + parcela_numero).
-- Divisao: o gasto continua com o valor total pago; a divisao guarda quanto outra pessoa deve (sem cobranca nenhuma).

CREATE TABLE compra_parcelada (
    id            BIGINT        GENERATED ALWAYS AS IDENTITY,
    usuario_id    BIGINT        NOT NULL,
    categoria_id  SMALLINT      NOT NULL,
    descricao     VARCHAR(120)  NOT NULL,
    valor_total   DECIMAL(12,2) NOT NULL,
    parcelas      SMALLINT      NOT NULL,
    data_primeira DATE          NOT NULL,
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_compra_parcelada PRIMARY KEY (id),
    CONSTRAINT fk_compra_parcelada_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuario (id) ON DELETE CASCADE ON UPDATE NO ACTION,
    CONSTRAINT fk_compra_parcelada_categoria FOREIGN KEY (categoria_id)
        REFERENCES categoria (id) ON DELETE RESTRICT ON UPDATE NO ACTION,
    CONSTRAINT ck_compra_parcelada_descricao CHECK (CHAR_LENGTH(TRIM(descricao)) > 0),
    CONSTRAINT ck_compra_parcelada_valor CHECK (valor_total > 0),
    CONSTRAINT ck_compra_parcelada_parcelas CHECK (parcelas BETWEEN 2 AND 24)
);

ALTER TABLE despesa
    ADD COLUMN compra_id       BIGINT,       -- nulo = gasto avulso
    ADD COLUMN parcela_numero  SMALLINT,
    ADD CONSTRAINT fk_despesa_compra FOREIGN KEY (compra_id)
        REFERENCES compra_parcelada (id) ON DELETE CASCADE ON UPDATE NO ACTION,
    ADD CONSTRAINT ck_despesa_parcela CHECK (
        (compra_id IS NULL AND parcela_numero IS NULL)
        OR (compra_id IS NOT NULL AND parcela_numero BETWEEN 1 AND 24));

CREATE INDEX ix_despesa_compra ON despesa (compra_id);

CREATE TABLE divisao (
    id          BIGINT        GENERATED ALWAYS AS IDENTITY,
    despesa_id  BIGINT        NOT NULL,
    pessoa      VARCHAR(60)   NOT NULL,
    valor       DECIMAL(12,2) NOT NULL,          -- quanto a pessoa deve
    recebido    BOOLEAN       NOT NULL DEFAULT FALSE,
    recebido_em DATE,
    criado_em   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_divisao PRIMARY KEY (id),
    CONSTRAINT fk_divisao_despesa FOREIGN KEY (despesa_id)
        REFERENCES despesa (id) ON DELETE CASCADE ON UPDATE NO ACTION,
    CONSTRAINT uq_divisao_despesa UNIQUE (despesa_id),
    CONSTRAINT ck_divisao_pessoa CHECK (CHAR_LENGTH(TRIM(pessoa)) > 0),
    CONSTRAINT ck_divisao_valor CHECK (valor > 0)
);
