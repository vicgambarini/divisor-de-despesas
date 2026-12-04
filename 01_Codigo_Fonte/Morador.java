
public class Morador {

    // Atributos
    private int id;
    private String nome;
    private String email;
    private boolean ativo;

    // Construtor
    public Morador(int id, String nome, String email) {
        this(id, nome, email, true);
    }

    public Morador(int id, String nome, String email, boolean ativo) {
        this.id = id;
        this.nome = nome;
        this.email = email;
        this.ativo = ativo;
    }

    // Métodos getters e setters
    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    // Método para exibir os dados
    @Override
    public String toString() {
        return nome;
    }
}
