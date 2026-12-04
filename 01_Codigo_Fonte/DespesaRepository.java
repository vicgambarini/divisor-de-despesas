
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public interface DespesaRepository {


    void salvar(Despesa despesa);

    List<Despesa> listarTodas();

    default void atualizar(Despesa despesa) {
        throw new UnsupportedOperationException("Atualização não implementada neste repositório.");
    }

    default void excluir(int idDespesa) {
        throw new UnsupportedOperationException("Exclusão não implementada neste repositório.");
    }

    default Map<Integer, Map<Integer, BigDecimal>> listarDivisoes() {
        return Collections.emptyMap();
    }
}