
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public class MySQLDespesaRepository implements DespesaRepository {

    private final int idMoradia;
    private final List<Morador> moradores;

    public MySQLDespesaRepository(
            int idMoradia,
            List<Morador> moradores) {
        this.idMoradia = idMoradia;
        this.moradores = moradores;
    }

    @Override
    public void salvar(Despesa despesa) {

        List<Morador> moradoresAtivos = new ArrayList<>();
        for (Morador morador : moradores) {
            if (morador.isAtivo()) moradoresAtivos.add(morador);
        }
        if (moradoresAtivos.isEmpty()) {
            throw new IllegalStateException(
                "Não existem moradores ativos para dividir a despesa."
            );
        }

        String sqlCategoria =
            "SELECT id FROM categoria " +
            "WHERE nome = ? AND id_moradia = ?";

        String sqlDespesa =
            "INSERT INTO despesa " +
            "(id_moradia, id_categoria, id_pagador, " +
            "descricao, valor, data_despesa, tipo_divisao) " +
            "VALUES (?, ?, ?, ?, ?, ?, 'IGUAL')";

        String sqlDivisao =
            "INSERT INTO divisao_despesa " +
            "(id_despesa, id_morador, valor_devido) " +
            "VALUES (?, ?, ?)";

        try (Connection conexao = Conexao.conectar()) {

            conexao.setAutoCommit(false);

            try {
                int idCategoria;

                // Encontrar o ID da categoria
                try (PreparedStatement stmt =
                        conexao.prepareStatement(sqlCategoria)) {

                    stmt.setString(1, despesa.getCategoria());
                    stmt.setInt(2, idMoradia);

                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                "Categoria não encontrada: " +
                                despesa.getCategoria()
                            );
                        }

                        idCategoria = rs.getInt("id");
                    }
                }

                // Inserir a despesa
                int idDespesa;

                try (PreparedStatement stmt =
                        conexao.prepareStatement(
                            sqlDespesa,
                            Statement.RETURN_GENERATED_KEYS
                        )) {

                    stmt.setInt(1, idMoradia);
                    stmt.setInt(2, idCategoria);
                    stmt.setInt(3, despesa.getPagador().getId());
                    stmt.setString(4, despesa.getDescricao());
                    stmt.setBigDecimal(
                        5,
                        despesa.getValor().setScale(2, RoundingMode.HALF_UP)
                    );
                    stmt.setDate(
                        6,
                        Date.valueOf(despesa.getData())
                    );

                    stmt.executeUpdate();

                    try (ResultSet rs = stmt.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                "Não foi possível obter o ID da despesa."
                            );
                        }

                        idDespesa = rs.getInt(1);
                    }
                }

                // Dividir o valor em centavos, sem perder dinheiro
                long totalCentavos = despesa.getValor()
                    .setScale(2, RoundingMode.HALF_UP)
                    .movePointRight(2)
                    .longValueExact();

                long centavosPorMorador =
                    totalCentavos / moradoresAtivos.size();

                long centavosRestantes =
                    totalCentavos % moradoresAtivos.size();

                // Salvar a parte de cada morador
                try (PreparedStatement stmt =
                        conexao.prepareStatement(sqlDivisao)) {

                    for (int i = 0; i < moradoresAtivos.size(); i++) {

                        long centavos = centavosPorMorador;

                        if (i < centavosRestantes) {
                            centavos++;
                        }

                        BigDecimal valorDevido =
                            BigDecimal.valueOf(centavos, 2);

                        stmt.setInt(1, idDespesa);
                        stmt.setInt(2, moradoresAtivos.get(i).getId());
                        stmt.setBigDecimal(3, valorDevido);

                        stmt.addBatch();
                    }

                    stmt.executeBatch();
                }

                // Confirmar todas as operações
                conexao.commit();

            } catch (Exception erro) {

                conexao.rollback();
                throw erro;
            }

        } catch (Exception erro) {
            throw new IllegalStateException(
                "Erro ao salvar despesa no MySQL: " +
                erro.getMessage(),
                erro
            );
        }
    }

    @Override
    public List<Despesa> listarTodas() {

        List<Despesa> despesas = new ArrayList<>();

        String sql =
            "SELECT d.id, d.descricao, d.valor, " +
            "d.data_despesa, c.nome AS categoria, " +
            "m.id AS id_pagador, u.nome AS nome_pagador, " +
            "u.email AS email_pagador " +
            "FROM despesa d " +
            "JOIN categoria c ON c.id = d.id_categoria " +
            "JOIN morador m ON m.id = d.id_pagador " +
            "JOIN usuario u ON u.id = m.id_usuario " +
            "WHERE d.id_moradia = ? " +
            "ORDER BY d.data_despesa, d.id";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, idMoradia);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {

                    Morador pagador = new Morador(
                        rs.getInt("id_pagador"),
                        rs.getString("nome_pagador"),
                        rs.getString("email_pagador")
                    );

                   Despesa despesa = new Despesa(
                        rs.getInt("id"),
                        rs.getString("descricao"),
                        rs.getString("categoria"),
                        rs.getBigDecimal("valor"),
                        pagador,
                        rs.getDate("data_despesa").toLocalDate()
                    );

                    despesas.add(despesa);
                }
            }

        } catch (SQLException erro) {
            throw new IllegalStateException(
                "Erro ao consultar despesas no MySQL.",
                erro
            );
        }

        return despesas;
    }

    @Override
    public Map<Integer, Map<Integer, BigDecimal>> listarDivisoes() {

        Map<Integer, Map<Integer, BigDecimal>> divisoes =
            new LinkedHashMap<>();

        String sql =
            "SELECT dd.id_despesa, dd.id_morador, dd.valor_devido " +
            "FROM divisao_despesa dd " +
            "JOIN despesa d ON d.id = dd.id_despesa " +
            "WHERE d.id_moradia = ? " +
            "ORDER BY dd.id_despesa, dd.id_morador";

        try (Connection conexao = Conexao.conectar();
            PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, idMoradia);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {

                    int idDespesa = rs.getInt("id_despesa");
                    int idMorador = rs.getInt("id_morador");

                    BigDecimal valorDevido =
                        rs.getBigDecimal("valor_devido");

                    divisoes
                        .computeIfAbsent(
                            idDespesa,
                            id -> new LinkedHashMap<>()
                        )
                        .put(idMorador, valorDevido);
                }
            }

        } catch (SQLException erro) {

            throw new IllegalStateException(
                "Erro ao consultar as divisões das despesas no MySQL.",
                erro
            );
        }

        return divisoes;
    }

    @Override
    public void atualizar(Despesa despesa) {
        String sqlCategoria =
            "SELECT id FROM categoria WHERE nome = ? AND id_moradia = ?";
        String sqlParticipantes =
            "SELECT id_morador FROM divisao_despesa " +
            "WHERE id_despesa = ? ORDER BY id_morador FOR UPDATE";
        String sqlAtualizar =
            "UPDATE despesa SET id_categoria = ?, id_pagador = ?, " +
            "descricao = ?, valor = ?, data_despesa = ? " +
            "WHERE id = ? AND id_moradia = ?";
        String sqlExcluirDivisoes =
            "DELETE FROM divisao_despesa WHERE id_despesa = ?";
        String sqlInserirDivisao =
            "INSERT INTO divisao_despesa " +
            "(id_despesa, id_morador, valor_devido) VALUES (?, ?, ?)";

        try (Connection conexao = Conexao.conectar()) {
            conexao.setAutoCommit(false);
            try {
                int idCategoria;
                try (PreparedStatement stmt = conexao.prepareStatement(sqlCategoria)) {
                    stmt.setString(1, despesa.getCategoria());
                    stmt.setInt(2, idMoradia);
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Categoria não encontrada: " + despesa.getCategoria());
                        }
                        idCategoria = rs.getInt("id");
                    }
                }

                List<Integer> participantes = new ArrayList<>();
                try (PreparedStatement stmt = conexao.prepareStatement(sqlParticipantes)) {
                    stmt.setInt(1, despesa.getId());
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) participantes.add(rs.getInt("id_morador"));
                    }
                }
                if (participantes.isEmpty()) {
                    throw new SQLException("A despesa não possui divisões cadastradas.");
                }

                try (PreparedStatement stmt = conexao.prepareStatement(sqlAtualizar)) {
                    stmt.setInt(1, idCategoria);
                    stmt.setInt(2, despesa.getPagador().getId());
                    stmt.setString(3, despesa.getDescricao());
                    stmt.setBigDecimal(4, despesa.getValor().setScale(2, RoundingMode.HALF_UP));
                    stmt.setDate(5, Date.valueOf(despesa.getData()));
                    stmt.setInt(6, despesa.getId());
                    stmt.setInt(7, idMoradia);
                    if (stmt.executeUpdate() != 1) {
                        throw new SQLException("Despesa não encontrada nesta moradia.");
                    }
                }

                try (PreparedStatement stmt = conexao.prepareStatement(sqlExcluirDivisoes)) {
                    stmt.setInt(1, despesa.getId());
                    stmt.executeUpdate();
                }

                long totalCentavos = despesa.getValor().setScale(2, RoundingMode.HALF_UP)
                    .movePointRight(2).longValueExact();
                long base = totalCentavos / participantes.size();
                long resto = totalCentavos % participantes.size();
                try (PreparedStatement stmt = conexao.prepareStatement(sqlInserirDivisao)) {
                    for (int i = 0; i < participantes.size(); i++) {
                        long centavos = base + (i < resto ? 1 : 0);
                        stmt.setInt(1, despesa.getId());
                        stmt.setInt(2, participantes.get(i));
                        stmt.setBigDecimal(3, BigDecimal.valueOf(centavos, 2));
                        stmt.addBatch();
                    }
                    stmt.executeBatch();
                }
                conexao.commit();
            } catch (Exception erro) {
                conexao.rollback();
                throw erro;
            }
        } catch (Exception erro) {
            throw new IllegalStateException("Erro ao atualizar despesa: " + erro.getMessage(), erro);
        }
    }

    @Override
    public void excluir(int idDespesa) {
        String sqlExcluirDivisoes = "DELETE FROM divisao_despesa WHERE id_despesa = ?";
        String sqlExcluirDespesa = "DELETE FROM despesa WHERE id = ? AND id_moradia = ?";

        try (Connection conexao = Conexao.conectar()) {
            conexao.setAutoCommit(false);
            try {
                try (PreparedStatement stmt = conexao.prepareStatement(sqlExcluirDivisoes)) {
                    stmt.setInt(1, idDespesa);
                    stmt.executeUpdate();
                }
                try (PreparedStatement stmt = conexao.prepareStatement(sqlExcluirDespesa)) {
                    stmt.setInt(1, idDespesa);
                    stmt.setInt(2, idMoradia);
                    if (stmt.executeUpdate() != 1) {
                        throw new SQLException("Despesa não encontrada nesta moradia.");
                    }
                }
                conexao.commit();
            } catch (Exception erro) {
                conexao.rollback();
                throw erro;
            }
        } catch (Exception erro) {
            throw new IllegalStateException("Erro ao excluir despesa: " + erro.getMessage(), erro);
        }
    }

}

