
import java.util.ArrayList;
import java.util.List;

public class Moradia {

    private String nome;
    private List<Morador> moradores;

    public Moradia(String nome) {
        this.nome = nome;
        this.moradores = new ArrayList<>();
    }

    // Adicionar morador
    public void adicionarMorador(Morador morador) {
        moradores.add(morador);
    }

    // Consultar moradores
    public List<Morador> getMoradores() {
        return moradores;
    }

    public String getNome() {
        return nome;
    }
}
