-- Contas do mes: contas fixas/recorrentes (aluguel, luz, internet...) com dia de vencimento
-- e o controle de pago por mes. Pagar uma conta gera uma despesa normal.

CREATE TABLE conta_fixa (
    id             BIGINT        GENERATED ALWAYS AS IDENTITY,
    usuario_id     BIGINT        NOT NULL,
    categoria_id   SMALLINT      NOT NULL,
    descricao      VARCHAR(120)  NOT NULL,
    valor          DECIMAL(12,2) NOT NULL,
    dia_vencimento SMALLINT      NOT NULL,
    mes_inicio     DATE          NOT NULL,   -- 1o dia do mes em que foi cadastrada: antes disso nao aparece
    ativa          BOOLEAN       NOT NULL DEFAULT TRUE,
    criado_em      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_conta_fixa PRIMARY KEY (id),
    CONSTRAINT fk_conta_fixa_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuario (id) ON DELETE CASCADE ON UPDATE NO ACTION,
    CONSTRAINT fk_conta_fixa_categoria FOREIGN KEY (categoria_id)
        REFERENCES categoria (id) ON DELETE RESTRICT ON UPDATE NO ACTION,
    CONSTRAINT ck_conta_fixa_descricao CHECK (CHAR_LENGTH(TRIM(descricao)) > 0),
    CONSTRAINT ck_conta_fixa_valor CHECK (valor > 0),
    CONSTRAINT ck_conta_fixa_dia CHECK (dia_vencimento BETWEEN 1 AND 31),
    CONSTRAINT ck_conta_fixa_mes_inicio CHECK (EXTRACT(DAY FROM mes_inicio) = 1)
);

CREATE TABLE conta_pagamento (
    id              BIGINT GENERATED ALWAYS AS IDENTITY,
    conta_id        BIGINT NOT NULL,
    mes_referencia  DATE   NOT NULL,         -- 1o dia do mes a que o pagamento se refere
    pago_em         DATE   NOT NULL,
    despesa_id      BIGINT NOT NULL,         -- despesa gerada; se ela for apagada, o pagamento some junto
    criado_em       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_conta_pagamento PRIMARY KEY (id),
    CONSTRAINT fk_conta_pagamento_conta FOREIGN KEY (conta_id)
        REFERENCES conta_fixa (id) ON DELETE CASCADE ON UPDATE NO ACTION,
    CONSTRAINT fk_conta_pagamento_despesa FOREIGN KEY (despesa_id)
        REFERENCES despesa (id) ON DELETE CASCADE ON UPDATE NO ACTION,
    CONSTRAINT uq_conta_pagamento_mes UNIQUE (conta_id, mes_referencia),
    CONSTRAINT uq_conta_pagamento_despesa UNIQUE (despesa_id),
    CONSTRAINT ck_conta_pagamento_mes CHECK (EXTRACT(DAY FROM mes_referencia) = 1),
    CONSTRAINT ck_conta_pagamento_data CHECK (pago_em >= DATE '2000-01-01')
);

CREATE INDEX ix_conta_fixa_usuario ON conta_fixa (usuario_id, ativa);
