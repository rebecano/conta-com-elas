-- =========================================================
-- Dados da demonstração (H2 em memória: recarregados a cada vez que a API sobe)
-- Senha de todas as pessoas: demo123
-- Roteiro das cenas: docs/roteiro-demonstracao.md
-- =========================================================

-- ---------- Pessoas ----------

INSERT INTO cliente (nome, cpf, email, senha, data_nascimento, perfil) VALUES
('Ana Souza',        '11122233301', 'ana@demo.com',      '$2a$10$A4s91Ia8Muhiei6uCCMaAO3Kza6i3GvydWalkRgJx/5VqVJ3HU.0q', '1992-04-18', 'CLIENTE'),
('Bia Lima',         '11122233302', 'bia@demo.com',      '$2a$10$A4s91Ia8Muhiei6uCCMaAO3Kza6i3GvydWalkRgJx/5VqVJ3HU.0q', '1997-09-02', 'CLIENTE'),
('Rafa Costa',       '11122233303', 'rafa@demo.com',     '$2a$10$A4s91Ia8Muhiei6uCCMaAO3Kza6i3GvydWalkRgJx/5VqVJ3HU.0q', '1989-01-25', 'CLIENTE'),
('Cida Oliveira',    '11122233304', 'cida@demo.com',     '$2a$10$A4s91Ia8Muhiei6uCCMaAO3Kza6i3GvydWalkRgJx/5VqVJ3HU.0q', '1958-05-14', 'CLIENTE'),
('Marcos Pereira',   '11122233305', 'marcos@demo.com',   '$2a$10$A4s91Ia8Muhiei6uCCMaAO3Kza6i3GvydWalkRgJx/5VqVJ3HU.0q', '1995-11-30', 'CLIENTE'),
('Carla Analista',   '11122233306', 'analista@demo.com', '$2a$10$A4s91Ia8Muhiei6uCCMaAO3Kza6i3GvydWalkRgJx/5VqVJ3HU.0q', '1990-07-07', 'ANALISTA');

-- ---------- Contas (CORRENTE = conta digital; POUPANCA = Cofre Delas) ----------
-- As datas de criação antigas deixam as contas parecidas com as da base de treino do modelo.

INSERT INTO conta (numero, tipo, saldo, status, data_criacao, cliente_id) VALUES
('100201', 'CORRENTE', 3000.00, 'ATIVA', DATEADD('DAY', -730, CURRENT_TIMESTAMP), (SELECT id FROM cliente WHERE email = 'ana@demo.com')),
('100202', 'POUPANCA', 2000.00, 'ATIVA', DATEADD('DAY', -200, CURRENT_TIMESTAMP), (SELECT id FROM cliente WHERE email = 'ana@demo.com')),
('200301', 'CORRENTE', 1200.00, 'ATIVA', DATEADD('DAY', -400, CURRENT_TIMESTAMP), (SELECT id FROM cliente WHERE email = 'bia@demo.com')),
('300401', 'CORRENTE',  800.00, 'ATIVA', DATEADD('DAY',  -60, CURRENT_TIMESTAMP), (SELECT id FROM cliente WHERE email = 'rafa@demo.com')),
('400501', 'CORRENTE', 3000.00, 'ATIVA', DATEADD('DAY', -1100, CURRENT_TIMESTAMP), (SELECT id FROM cliente WHERE email = 'cida@demo.com')),
('500601', 'CORRENTE',    0.00, 'ATIVA', DATEADD('DAY',  -45, CURRENT_TIMESTAMP), (SELECT id FROM cliente WHERE email = 'marcos@demo.com'));

-- ---------- Histórico da Ana ----------
-- Já transferiu para a Bia antes: na cena 1, a Bia é um destino conhecido.

INSERT INTO transacao (tipo, modalidade, categoria, valor, saldo_antes, conta_origem_id, conta_destino_id, data_hora, status, probabilidade_fraude) VALUES
('DEPOSITO',      'NAO_SE_APLICA', 'deposito', 5500.00,    0.00, (SELECT id FROM conta WHERE numero = '100201'), NULL,                                          DATEADD('DAY', -30, CURRENT_TIMESTAMP), 'CONCLUIDA', NULL),
('GUARDAR_COFRE', 'NAO_SE_APLICA', 'cofre',    2000.00, 5500.00, (SELECT id FROM conta WHERE numero = '100201'), (SELECT id FROM conta WHERE numero = '100202'), DATEADD('DAY', -20, CURRENT_TIMESTAMP), 'CONCLUIDA', NULL),
('TRANSFERENCIA', 'PIX',           'familia',   300.00, 3500.00, (SELECT id FROM conta WHERE numero = '100201'), (SELECT id FROM conta WHERE numero = '200301'), DATEADD('DAY', -10, CURRENT_TIMESTAMP), 'CONCLUIDA', 0.0),
('TRANSFERENCIA', 'PIX',           'lazer',     200.00, 3200.00, (SELECT id FROM conta WHERE numero = '100201'), (SELECT id FROM conta WHERE numero = '200301'), DATEADD('DAY',  -3, CURRENT_TIMESTAMP), 'CONCLUIDA', 0.0);

-- ---------- Bia: uma transferência já retida, para a tela da analista ----------
-- O valor (1.800) já saiu do saldo da Bia e está reservado.

INSERT INTO transacao (tipo, modalidade, categoria, valor, saldo_antes, conta_origem_id, conta_destino_id, data_hora, status, probabilidade_fraude, motivo) VALUES
('DEPOSITO',      'NAO_SE_APLICA', 'deposito', 3000.00,    0.00, (SELECT id FROM conta WHERE numero = '200301'), NULL,                                          DATEADD('DAY',  -15, CURRENT_TIMESTAMP), 'CONCLUIDA', NULL, NULL),
('TRANSFERENCIA', 'PIX',           'outros',   1800.00, 3000.00, (SELECT id FROM conta WHERE numero = '200301'), (SELECT id FROM conta WHERE numero = '300401'), DATEADD('HOUR',  -2, CURRENT_TIMESTAMP), 'RETIDA',    0.42, 'Transação retida para confirmação. O valor ficou reservado.');

-- ---------- Rafa ----------

INSERT INTO transacao (tipo, modalidade, categoria, valor, saldo_antes, conta_origem_id, conta_destino_id, data_hora, status, probabilidade_fraude) VALUES
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 800.00, 0.00, (SELECT id FROM conta WHERE numero = '300401'), NULL, DATEADD('DAY', -50, CURRENT_TIMESTAMP), 'CONCLUIDA', NULL);

-- ---------- Cida: 15 operações nas últimas 24 horas (padrão de golpe do Projeto 3) ----------
-- Na base de treino, a partir de 14 operações em 24h, a probabilidade passa de 0,5.

INSERT INTO transacao (tipo, modalidade, categoria, valor, saldo_antes, conta_origem_id, data_hora, status) VALUES
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00,    0.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -900, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00,  200.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -840, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00,  400.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -780, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00,  600.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -720, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00,  800.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -660, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00, 1000.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -600, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00, 1200.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -540, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00, 1400.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -480, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00, 1600.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -420, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00, 1800.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -360, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00, 2000.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -300, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00, 2200.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -240, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00, 2400.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -180, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00, 2600.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE', -120, CURRENT_TIMESTAMP), 'CONCLUIDA'),
('DEPOSITO', 'NAO_SE_APLICA', 'deposito', 200.00, 2800.00, (SELECT id FROM conta WHERE numero = '400501'), DATEADD('MINUTE',  -60, CURRENT_TIMESTAMP), 'CONCLUIDA');
