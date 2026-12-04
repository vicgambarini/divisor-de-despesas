
import java.sql.Connection;
import java.sql.SQLException;

public class TesteConexao {

    public static void main(String[] args) {

        try (Connection conexao = Conexao.conectar()) {

            System.out.println("================================");
            System.out.println("CONEXÃO REALIZADA COM SUCESSO!");
            System.out.println("Banco: divisor_despesas");
            System.out.println("================================");

        } catch (SQLException erro) {

            System.out.println("ERRO AO CONECTAR AO MYSQL!");

            erro.printStackTrace();
        }
    }
}
