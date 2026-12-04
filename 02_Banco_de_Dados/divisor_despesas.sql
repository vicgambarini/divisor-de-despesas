-- =====================================================
-- Divisor de Despesas - Moradia Estudantil
-- MySQL 8.0+
-- =====================================================
DROP DATABASE IF EXISTS divisor_despesas;
CREATE DATABASE divisor_despesas
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE divisor_despesas;

-- ---------- TABELAS ----------

CREATE TABLE usuario (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  nome       VARCHAR(100) NOT NULL,
  email      VARCHAR(120) NOT NULL UNIQUE,
  senha_hash VARCHAR(100) NOT NULL, -- PBKDF2WithHmacSHA256
  perfil     ENUM('MORADOR','ADMIN') NOT NULL DEFAULT 'MORADOR'
) ENGINE=InnoDB;

CREATE TABLE moradia (
  id       INT AUTO_INCREMENT PRIMARY KEY,
  nome     VARCHAR(100) NOT NULL,
  endereco VARCHAR(200),
  id_admin INT NOT NULL,
  FOREIGN KEY (id_admin) REFERENCES usuario(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- Reentrada: o DAO deve reativar a linha existente
-- UPDATE morador SET ativo = TRUE, data_saida = NULL WHERE id_usuario = ? AND id_moradia = ?;
CREATE TABLE morador (
  id           INT AUTO_INCREMENT PRIMARY KEY,
  id_usuario   INT NOT NULL,
  id_moradia   INT NOT NULL,
  data_entrada DATE NOT NULL,
  data_saida   DATE NULL,
  ativo        BOOLEAN NOT NULL DEFAULT TRUE,
  UNIQUE (id_usuario, id_moradia),
  FOREIGN KEY (id_usuario) REFERENCES usuario(id) ON DELETE RESTRICT,
  FOREIGN KEY (id_moradia) REFERENCES moradia(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE categoria (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  nome       VARCHAR(60) NOT NULL,
  id_moradia INT NOT NULL,
  UNIQUE (id_moradia, nome),
  FOREIGN KEY (id_moradia) REFERENCES moradia(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Regra no DAO: SUM(divisao_despesa.valor_devido) = despesa.valor
-- (inserir despesa + divisões na mesma transação; rollback se diferir;
--  em divisão IGUAL, o centavo restante vai para o pagador)
CREATE TABLE despesa (
  id           INT AUTO_INCREMENT PRIMARY KEY,
  id_moradia   INT NOT NULL,
  id_categoria INT NOT NULL,
  id_pagador   INT NOT NULL,                     -- morador que pagou
  descricao    VARCHAR(150) NOT NULL,
  valor        DECIMAL(10,2) NOT NULL CHECK (valor > 0),
  data_despesa DATE NOT NULL,
  tipo_divisao ENUM('IGUAL','PERCENTUAL','PERSONALIZADO') NOT NULL DEFAULT 'IGUAL',
  FOREIGN KEY (id_moradia)   REFERENCES moradia(id)   ON DELETE CASCADE,
  FOREIGN KEY (id_categoria) REFERENCES categoria(id) ON DELETE RESTRICT,
  FOREIGN KEY (id_pagador)   REFERENCES morador(id)   ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE divisao_despesa (
  id           INT AUTO_INCREMENT PRIMARY KEY,
  id_despesa   INT NOT NULL,
  id_morador   INT NOT NULL,
  valor_devido DECIMAL(10,2) NOT NULL CHECK (valor_devido >= 0),
  percentual   DECIMAL(5,2) NULL CHECK (percentual BETWEEN 0 AND 100),
  UNIQUE (id_despesa, id_morador),
  FOREIGN KEY (id_despesa) REFERENCES despesa(id) ON DELETE CASCADE,
  FOREIGN KEY (id_morador) REFERENCES morador(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE pagamento (
  id             INT AUTO_INCREMENT PRIMARY KEY,
  id_moradia     INT NOT NULL,
  id_pagador     INT NOT NULL,
  id_recebedor   INT NOT NULL,
  valor          DECIMAL(10,2) NOT NULL CHECK (valor > 0),
  data_pagamento DATE NOT NULL,
  observacao     VARCHAR(200),
  CHECK (id_pagador <> id_recebedor),
  FOREIGN KEY (id_moradia)   REFERENCES moradia(id) ON DELETE CASCADE,
  FOREIGN KEY (id_pagador)   REFERENCES morador(id) ON DELETE RESTRICT,
  FOREIGN KEY (id_recebedor) REFERENCES morador(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE conta_recorrente (
  id                INT AUTO_INCREMENT PRIMARY KEY,
  id_moradia        INT NOT NULL,
  id_categoria      INT NOT NULL,
  descricao         VARCHAR(150) NOT NULL,
  valor             DECIMAL(10,2) NOT NULL CHECK (valor > 0),
  dia_vencimento    TINYINT NOT NULL CHECK (dia_vencimento BETWEEN 1 AND 31),
  ativa             BOOLEAN NOT NULL DEFAULT TRUE,
  ultimo_mes_gerado CHAR(7) NULL,                -- 'YYYY-MM', evita alertas/lançamentos duplicados
  FOREIGN KEY (id_moradia)   REFERENCES moradia(id)   ON DELETE CASCADE,
  FOREIGN KEY (id_categoria) REFERENCES categoria(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE orcamento (
  id           INT AUTO_INCREMENT PRIMARY KEY,
  id_moradia   INT NOT NULL,
  id_categoria INT NOT NULL,
  mes_ano      DATE NOT NULL,                    -- sempre dia 01
  valor_limite DECIMAL(10,2) NOT NULL CHECK (valor_limite > 0),
  UNIQUE (id_moradia, id_categoria, mes_ano),
  FOREIGN KEY (id_moradia)   REFERENCES moradia(id)   ON DELETE CASCADE,
  FOREIGN KEY (id_categoria) REFERENCES categoria(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------- ÍNDICES ----------
CREATE INDEX idx_despesa_moradia_data ON despesa (id_moradia, data_despesa);
CREATE INDEX idx_pagamento_moradia    ON pagamento (id_moradia, data_pagamento);

-- ---------- VIEW DE SALDO ----------
-- saldo > 0: o morador tem a receber | saldo < 0: o morador deve
CREATE VIEW vw_saldo_morador AS
SELECT m.id AS id_morador,
       m.id_moradia,
       u.nome,
       COALESCE((SELECT SUM(d.valor) FROM despesa d WHERE d.id_pagador = m.id), 0)
     - COALESCE((SELECT SUM(dd.valor_devido) FROM divisao_despesa dd WHERE dd.id_morador = m.id), 0)
     + COALESCE((SELECT SUM(p.valor) FROM pagamento p WHERE p.id_pagador = m.id), 0)
     - COALESCE((SELECT SUM(p.valor) FROM pagamento p WHERE p.id_recebedor = m.id), 0)
       AS saldo
FROM morador m
JOIN usuario u ON u.id = m.id_usuario;

-- ---------- DADOS DE EXEMPLO ----------
-- senha_hash fictício: substituir por hash BCrypt real na aplicação
INSERT INTO usuario (nome, email, senha_hash, perfil) VALUES
 ('Ana Souza',   'ana@email.com',   '$2a$10$HASH_FICTICIO_ANA',   'ADMIN'),
 ('Bruno Lima',  'bruno@email.com', '$2a$10$HASH_FICTICIO_BRUNO', 'MORADOR'),
 ('Carla Dias',  'carla@email.com', '$2a$10$HASH_FICTICIO_CARLA', 'MORADOR');

INSERT INTO moradia (nome, endereco, id_admin) VALUES
 ('República Central', 'Rua das Flores, 100 - São Paulo/SP', 1);

INSERT INTO morador (id_usuario, id_moradia, data_entrada) VALUES
 (1, 1, '2026-02-01'), (2, 1, '2026-02-01'), (3, 1, '2026-03-01');

INSERT INTO categoria (nome, id_moradia) VALUES
 ('Aluguel', 1), ('Internet', 1), ('Energia', 1), ('Mercado', 1);

INSERT INTO despesa (id_moradia, id_categoria, id_pagador, descricao, valor, data_despesa, tipo_divisao) VALUES
 (1, 4, 1, 'Compras do mês',   150.00, '2026-11-03', 'IGUAL'),
 (1, 2, 2, 'Internet novembro', 120.00, '2026-11-05', 'IGUAL'),
 (1, 3, 3, 'Conta de luz',      200.00, '2026-11-08', 'PERCENTUAL');

INSERT INTO divisao_despesa (id_despesa, id_morador, valor_devido, percentual) VALUES
 (1, 1, 50.00, NULL), (1, 2, 50.00, NULL), (1, 3, 50.00, NULL),
 (2, 1, 40.00, NULL), (2, 2, 40.00, NULL), (2, 3, 40.00, NULL),
 (3, 1, 100.00, 50.00), (3, 2, 50.00, 25.00), (3, 3, 50.00, 25.00);

INSERT INTO pagamento (id_moradia, id_pagador, id_recebedor, valor, data_pagamento, observacao) VALUES
 (1, 2, 1, 10.00, '2026-11-10', 'Acerto parcial');

INSERT INTO conta_recorrente (id_moradia, id_categoria, descricao, valor, dia_vencimento) VALUES
 (1, 1, 'Aluguel',  1800.00, 5),
 (1, 2, 'Internet',  120.00, 10);

INSERT INTO orcamento (id_moradia, id_categoria, mes_ano, valor_limite) VALUES
 (1, 4, '2026-11-01', 600.00),
 (1, 3, '2026-11-01', 250.00);

-- Teste rápido:
-- SELECT * FROM vw_saldo_morador;