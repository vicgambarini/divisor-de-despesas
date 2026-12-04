
import java.math.BigDecimal;
import java.time.LocalDate;

public class Despesa {

    private int id;
    private String descricao;
    private String categoria;
    private BigDecimal valor;
    private LocalDate data;
    private Morador pagador;

    public Despesa(
            int id,
            String descricao,
            String categoria,
            BigDecimal valor,
            Morador pagador) {
        this.id = id;
        this.descricao = descricao;
        this.categoria = categoria;
        this.valor = valor;
        this.pagador = pagador;
        this.data = LocalDate.now();
    }

    
    public Despesa(
        int id,
        String descricao,
        String categoria,
        BigDecimal valor,
        Morador pagador,
        LocalDate data) {

        this.id = id;
        this.descricao = descricao;
        this.categoria = categoria;
        this.valor = valor;
        this.pagador = pagador;
        this.data = data;
    }


    public int getId() {
        return id;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getCategoria() {
        return categoria;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getData() {
        return data;
    }

    public Morador getPagador() {
        return pagador;
    }

    @Override
    public String toString() {
        return id + " - " + descricao;
    }
}
