
import javax.swing.SwingUtilities;
import java.sql.SQLException;
import java.util.List;

public class Main {

    public static void main(String[] args) {

        try {
            // ID 1 corresponde à República Central
            int idMoradia = 1;

            Moradia moradia = new Moradia("República Central");

            // Carregar moradores do MySQL
            for (Morador morador : MoradorDAO.listarPorMoradia(idMoradia)) {
                moradia.adicionarMorador(morador);
            }

            // Carregar categorias do MySQL
            List<String> categorias =
                    CategoriaDAO.listarPorMoradia(idMoradia);

            // Usar o repositório conectado ao MySQL
            DespesaRepository repository =
                    new MySQLDespesaRepository(
                            idMoradia,
                            moradia.getMoradores()
                    );

            DespesaService service =
                    new DespesaService(repository, moradia);

            // Abrir a interface
            SwingUtilities.invokeLater(() -> {
                TelaPrincipal tela =
                        new TelaPrincipal(moradia, service, categorias, idMoradia);

                tela.setVisible(true);
            });

        } catch (SQLException e) {
            System.out.println("Erro ao carregar dados do banco de dados:");
            e.printStackTrace();
        }
    }
}
