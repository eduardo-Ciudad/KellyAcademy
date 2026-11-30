CREATE TABLE uso_ia_mensal (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    mes DATE NOT NULL,
    qtd_correcoes INT NOT NULL DEFAULT 0,
    qtd_transcricoes INT NOT NULL DEFAULT 0,
    CONSTRAINT uq_uso_ia_mensal_usuario_mes UNIQUE (usuario_id, mes),
    CONSTRAINT ck_uso_ia_mensal_mes_dia_um CHECK (EXTRACT(DAY FROM mes) = 1),
    CONSTRAINT ck_uso_ia_mensal_qtd_correcoes CHECK (qtd_correcoes >= 0),
    CONSTRAINT ck_uso_ia_mensal_qtd_transcricoes CHECK (qtd_transcricoes >= 0)
);

INSERT INTO uso_ia_mensal (usuario_id, mes, qtd_correcoes, qtd_transcricoes)
SELECT usuario_id,
       date_trunc('month', data)::date,
       SUM(qtd_correcoes),
       SUM(qtd_transcricoes)
FROM uso_ia_diario
WHERE data >= date_trunc('month', CURRENT_DATE)::date
GROUP BY usuario_id, date_trunc('month', data)::date;