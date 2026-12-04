
import java.sql.SQLException;

public class TesteCategoria {

    public static void main(String[] args) {

        try {
            for (String categoria :
                    CategoriaDAO.listarPorMoradia(1)) {

                System.out.println(categoria);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
