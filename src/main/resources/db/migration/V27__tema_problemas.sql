
CREATE TABLE tema_problemas (
    tema_id UUID NOT NULL REFERENCES temas(id) ON DELETE CASCADE,
    problema_id UUID NOT NULL REFERENCES problemas_sociais(id),
    ordem SMALLINT NOT NULL,
    PRIMARY KEY (tema_id, problema_id),
    CONSTRAINT uq_tema_problemas_ordem UNIQUE (tema_id, ordem),
    CONSTRAINT ck_tema_problemas_ordem CHECK (ordem BETWEEN 1 AND 5)
);

CREATE INDEX idx_tema_problemas_problema ON tema_problemas(problema_id);

INSERT INTO tema_problemas (tema_id, problema_id, ordem)
SELECT t.id, p.id, v.ordem
FROM (VALUES
    ('Perspectivas acerca do envelhecimento na sociedade brasileira', 'etarismo', 1),
    ('Perspectivas acerca do envelhecimento na sociedade brasileira', 'inclusao-pessoa-idosa', 2),
    ('Perspectivas acerca do envelhecimento na sociedade brasileira', 'cuidado-pessoa-idosa', 3),
    ('Perspectivas acerca do envelhecimento na sociedade brasileira', 'autonomia-pessoa-idosa', 4),

    ('Desafios para a valorização da herança africana no Brasil', 'racismo', 1),
    ('Desafios para a valorização da herança africana no Brasil', 'identidade', 2),
    ('Desafios para a valorização da herança africana no Brasil', 'discriminacao', 3),

    ('Desafios para o enfrentamento da invisibilidade do trabalho de cuidado realizado pela mulher no Brasil', 'trabalho-cuidado', 1),
    ('Desafios para o enfrentamento da invisibilidade do trabalho de cuidado realizado pela mulher no Brasil', 'sexismo', 2),
    ('Desafios para o enfrentamento da invisibilidade do trabalho de cuidado realizado pela mulher no Brasil', 'trabalho-domestico', 3),

    ('Desafios para a valorização de comunidades e povos tradicionais no Brasil', 'direitos-indigenas', 1),
    ('Desafios para a valorização de comunidades e povos tradicionais no Brasil', 'cultura-memoria-indigena', 2),
    ('Desafios para a valorização de comunidades e povos tradicionais no Brasil', 'territorio-indigena', 3),

    ('Invisibilidade e registro civil: garantia de acesso à cidadania no Brasil', 'populacao-rua', 1),
    ('Invisibilidade e registro civil: garantia de acesso à cidadania no Brasil', 'pobreza', 2),
    ('Invisibilidade e registro civil: garantia de acesso à cidadania no Brasil', 'trabalhos-invisibilizados', 3),

    ('O estigma associado às doenças mentais na sociedade brasileira', 'saude-mental', 1),
    ('O estigma associado às doenças mentais na sociedade brasileira', 'discriminacao', 2),
    ('O estigma associado às doenças mentais na sociedade brasileira', 'sus-acesso-saude', 3),

    ('Democratização do acesso ao cinema no Brasil', 'segregacao-urbana', 1),
    ('Democratização do acesso ao cinema no Brasil', 'identidade', 2),

    ('Manipulação do comportamento do usuário pelo controle de dados na internet', 'dados-privacidade', 1),
    ('Manipulação do comportamento do usuário pelo controle de dados na internet', 'algoritmos', 2),
    ('Manipulação do comportamento do usuário pelo controle de dados na internet', 'plataformas-digitais', 3),

    ('Desafios para a formação educacional de surdos no Brasil', 'inclusao-escolar-pcd', 1),
    ('Desafios para a formação educacional de surdos no Brasil', 'acessibilidade', 2),
    ('Desafios para a formação educacional de surdos no Brasil', 'inclusao-educacional', 3),

    ('Barreiras à acessibilidade digital para pessoas cegas e com baixa visão no Brasil', 'deficiencia-visual', 1),
    ('Barreiras à acessibilidade digital para pessoas cegas e com baixa visão no Brasil', 'acessibilidade', 2),
    ('Barreiras à acessibilidade digital para pessoas cegas e com baixa visão no Brasil', 'inclusao-digital', 3),

    ('Desafios para a efetivação da cidadania da população em situação de rua no Brasil', 'populacao-rua', 1),
    ('Desafios para a efetivação da cidadania da população em situação de rua no Brasil', 'pobreza', 2),
    ('Desafios para a efetivação da cidadania da população em situação de rua no Brasil', 'moradia', 3),

    ('Desafios para a efetivação da inclusão educacional das pessoas com deficiência no Brasil', 'inclusao-escolar-pcd', 1),
    ('Desafios para a efetivação da inclusão educacional das pessoas com deficiência no Brasil', 'inclusao-educacional', 2),
    ('Desafios para a efetivação da inclusão educacional das pessoas com deficiência no Brasil', 'neurodiversidade-escola', 3),

    ('Desafios para a garantia de proteção social aos trabalhadores de plataformas digitais no Brasil', 'plataformizacao-trabalho', 1),
    ('Desafios para a garantia de proteção social aos trabalhadores de plataformas digitais no Brasil', 'precarizacao-trabalho', 2),
    ('Desafios para a garantia de proteção social aos trabalhadores de plataformas digitais no Brasil', 'plataformas-digitais', 3),

    ('Desafios para a garantia do direito à cidade às populações vulneráveis no Brasil', 'segregacao-urbana', 1),
    ('Desafios para a garantia do direito à cidade às populações vulneráveis no Brasil', 'moradia', 2),
    ('Desafios para a garantia do direito à cidade às populações vulneráveis no Brasil', 'populacao-rua', 3),

    ('Desafios para a garantia do direito à vida da juventude brasileira', 'violencia-juventude', 1),
    ('Desafios para a garantia do direito à vida da juventude brasileira', 'violencia-racial', 2),
    ('Desafios para a garantia do direito à vida da juventude brasileira', 'violencia-urbana', 3),

    ('Desafios para a garantia dos direitos de crianças e adolescentes nos ambientes digitais brasileiros', 'infancia-digital', 1),
    ('Desafios para a garantia dos direitos de crianças e adolescentes nos ambientes digitais brasileiros', 'protecao-integral', 2),
    ('Desafios para a garantia dos direitos de crianças e adolescentes nos ambientes digitais brasileiros', 'dados-privacidade', 3),

    ('Desafios para a identificação e inclusão de estudantes com altas habilidades ou superdotação na educação brasileira', 'altas-habilidades-superdotacao', 1),
    ('Desafios para a identificação e inclusão de estudantes com altas habilidades ou superdotação na educação brasileira', 'inclusao-educacional', 2),

    ('Desafios para a inclusão educacional de pessoas com deficiência visual no Brasil', 'deficiencia-visual', 1),
    ('Desafios para a inclusão educacional de pessoas com deficiência visual no Brasil', 'inclusao-escolar-pcd', 2),
    ('Desafios para a inclusão educacional de pessoas com deficiência visual no Brasil', 'acessibilidade', 3),

    ('Desafios para a preservação da integridade da informação diante de conteúdos sintéticos no Brasil', 'desinformacao-deepfakes', 1),
    ('Desafios para a preservação da integridade da informação diante de conteúdos sintéticos no Brasil', 'algoritmos', 2),
    ('Desafios para a preservação da integridade da informação diante de conteúdos sintéticos no Brasil', 'plataformas-digitais', 3),

    ('Desafios para a preservação dos conhecimentos transmitidos oralmente no Brasil', 'cultura-memoria-indigena', 1),
    ('Desafios para a preservação dos conhecimentos transmitidos oralmente no Brasil', 'identidade', 2),

    ('Desafios para a redução da desigualdade territorial no acesso a cuidados no Brasil', 'trabalho-cuidado', 1),
    ('Desafios para a redução da desigualdade territorial no acesso a cuidados no Brasil', 'desigualdade-saude', 2),
    ('Desafios para a redução da desigualdade territorial no acesso a cuidados no Brasil', 'sus-acesso-saude', 3),

    ('Desafios para a superação do analfabetismo entre jovens e adultos no Brasil', 'eja', 1),
    ('Desafios para a superação do analfabetismo entre jovens e adultos no Brasil', 'alfabetizacao', 2),
    ('Desafios para a superação do analfabetismo entre jovens e adultos no Brasil', 'evasao-escolar', 3),

    ('Desafios para a valorização de mestras e mestres das culturas populares no Brasil', 'identidade', 1),
    ('Desafios para a valorização de mestras e mestres das culturas populares no Brasil', 'cultura-memoria-indigena', 2),

    ('Desafios para o acolhimento em saúde mental de jovens no Brasil', 'saude-mental', 1),
    ('Desafios para o acolhimento em saúde mental de jovens no Brasil', 'perspectiva-futuro', 2),
    ('Desafios para o acolhimento em saúde mental de jovens no Brasil', 'sus-acesso-saude', 3),

    ('Desafios para o enfrentamento da sobrecarga de cuidadores familiares no Brasil', 'trabalho-cuidado', 1),
    ('Desafios para o enfrentamento da sobrecarga de cuidadores familiares no Brasil', 'cuidado-pessoa-idosa', 2),
    ('Desafios para o enfrentamento da sobrecarga de cuidadores familiares no Brasil', 'sexismo', 3),

    ('Desafios para o enfrentamento da violência sexual contra crianças e adolescentes no Brasil', 'protecao-integral', 1),
    ('Desafios para o enfrentamento da violência sexual contra crianças e adolescentes no Brasil', 'violencia-genero', 2),
    ('Desafios para o enfrentamento da violência sexual contra crianças e adolescentes no Brasil', 'infancia-digital', 3),

    ('Desafios para o enfrentamento de novas formas de violência contra as mulheres no Brasil', 'violencia-genero', 1),
    ('Desafios para o enfrentamento de novas formas de violência contra as mulheres no Brasil', 'sexismo', 2),
    ('Desafios para o enfrentamento de novas formas de violência contra as mulheres no Brasil', 'plataformas-digitais', 3),

    ('Desafios para reduzir a vulnerabilidade social diante de eventos climáticos extremos nas cidades brasileiras', 'calor-extremo', 1),
    ('Desafios para reduzir a vulnerabilidade social diante de eventos climáticos extremos nas cidades brasileiras', 'justica-climatica', 2),
    ('Desafios para reduzir a vulnerabilidade social diante de eventos climáticos extremos nas cidades brasileiras', 'segregacao-urbana', 3),

    ('Obstáculos ao diagnóstico precoce de alterações visuais na infância brasileira', 'prevencao-saude', 1),
    ('Obstáculos ao diagnóstico precoce de alterações visuais na infância brasileira', 'deficiencia-visual', 2),
    ('Obstáculos ao diagnóstico precoce de alterações visuais na infância brasileira', 'desigualdade-saude', 3)
) AS v(titulo, slug, ordem)
JOIN temas t ON t.titulo = v.titulo AND t.origem IN ('ENEM_OFICIAL', 'PREVISAO')
JOIN problemas_sociais p ON p.slug = v.slug;

DO $$
DECLARE
    total INTEGER;
BEGIN
    SELECT COUNT(*) INTO total FROM tema_problemas;
    IF total <> 84 THEN
        RAISE EXCEPTION 'tema_problemas: esperado 84 vínculos, inseridos %', total;
    END IF;
END $$;