
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

public class MoradorDAO {

    public static List<Morador> listarPorMoradia(int idMoradia)
            throws SQLException {

        List<Morador> moradores = new ArrayList<>();

        String sql = """
            SELECT m.id, u.nome, u.email, m.ativo
            FROM morador m
            JOIN usuario u ON u.id = m.id_usuario
            WHERE m.id_moradia = ?
            ORDER BY u.nome
            """;

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, idMoradia);

            try (ResultSet resultado = stmt.executeQuery()) {
                while (resultado.next()) {
                    moradores.add(new Morador(
                        resultado.getInt("id"),
                        resultado.getString("nome"),
                        resultado.getString("email"),
                        resultado.getBoolean("ativo")
                    ));
                }
            }
        }

        return moradores;
    }

    // Cadastrar um novo morador no MySQL
    public static Morador cadastrar(
            String nome,
            String email,
            char[] senha,
            int idMoradia) throws SQLException {

        String senhaHash = PasswordUtil.hashPassword(senha);

        String sqlUsuario =
            "INSERT INTO usuario (nome, email, senha_hash) " +
            "VALUES (?, ?, ?)";

        String sqlMorador =
            "INSERT INTO morador " +
            "(id_usuario, id_moradia, data_entrada) " +
            "VALUES (?, ?, ?)";

        try (Connection conexao = Conexao.conectar()) {

            conexao.setAutoCommit(false);

            try {
                int idUsuario;

                // Criar usuário
                try (PreparedStatement stmt = conexao.prepareStatement(
                        sqlUsuario, Statement.RETURN_GENERATED_KEYS)) {

                    stmt.setString(1, nome);
                    stmt.setString(2, email);
                    stmt.setString(3, senhaHash);

                    stmt.executeUpdate();

                    try (ResultSet rs = stmt.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                "Não foi possível obter o ID do usuário."
                            );
                        }

                        idUsuario = rs.getInt(1);
                    }
                }

                int idMorador;

                // Associar usuário à moradia
                try (PreparedStatement stmt = conexao.prepareStatement(
                        sqlMorador, Statement.RETURN_GENERATED_KEYS)) {

                    stmt.setInt(1, idUsuario);
                    stmt.setInt(2, idMoradia);
                    stmt.setDate(3, new Date(System.currentTimeMillis()));

                    stmt.executeUpdate();

                    try (ResultSet rs = stmt.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                "Não foi possível obter o ID do morador."
                            );
                        }

                        idMorador = rs.getInt(1);
                    }
                }

                conexao.commit();

                return new Morador(idMorador, nome, email);

            } catch (SQLException erro) {

                conexao.rollback();
                throw erro;
            }
        }
    }
    // Atualizar nome e e-mail do usuário associado ao morador
    public static void atualizar(int idMorador, String nome, String email)
            throws SQLException {

        String sql = "UPDATE usuario u " +
                     "JOIN morador m ON m.id_usuario = u.id " +
                     "SET u.nome = ?, u.email = ? " +
                     "WHERE m.id = ?";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {
            stmt.setString(1, nome);
            stmt.setString(2, email);
            stmt.setInt(3, idMorador);

            if (stmt.executeUpdate() != 1) {
                throw new SQLException("Morador não encontrado para atualização.");
            }
        }
    }

    // Desativar sem apagar o histórico financeiro
    public static void desativar(int idMorador) throws SQLException {

        String sql = "UPDATE morador " +
                     "SET ativo = FALSE, data_saida = ? " +
                     "WHERE id = ? AND ativo = TRUE";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {
            stmt.setDate(1, new Date(System.currentTimeMillis()));
            stmt.setInt(2, idMorador);

            if (stmt.executeUpdate() != 1) {
                throw new SQLException("Morador não encontrado ou já desativado.");
            }
        }
    }

    // Reativar um morador preservando seu histórico financeiro
    public static void reativar(int idMorador) throws SQLException {

        String sql = "UPDATE morador " +
                     "SET ativo = TRUE, data_saida = NULL " +
                     "WHERE id = ? AND ativo = FALSE";

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {
            stmt.setInt(1, idMorador);

            if (stmt.executeUpdate() != 1) {
                throw new SQLException("Morador não encontrado ou já está ativo.");
            }
        }
    }

}

