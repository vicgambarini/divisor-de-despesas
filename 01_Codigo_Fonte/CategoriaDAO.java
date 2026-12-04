
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CategoriaDAO {

    public static List<String> listarPorMoradia(int idMoradia)
            throws SQLException {

        List<String> categorias = new ArrayList<>();

        String sql = """
            SELECT nome
            FROM categoria
            WHERE id_moradia = ?
            ORDER BY nome
            """;

        try (Connection conexao = Conexao.conectar();
             PreparedStatement stmt = conexao.prepareStatement(sql)) {

            stmt.setInt(1, idMoradia);

            try (ResultSet resultado = stmt.executeQuery()) {
                while (resultado.next()) {
                    categorias.add(resultado.getString("nome"));
                }
            }
        }

        return categorias;
    }
}
