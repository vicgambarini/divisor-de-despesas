
import java.util.ArrayList;
import java.util.List;

public class MemoriaDespesaRepository implements DespesaRepository {

    private List<Despesa> despesas = new ArrayList<>();

    @Override
    public void salvar(Despesa despesa) {
        despesas.add(despesa);
    }

    @Override
    public List<Despesa> listarTodas() {
        return despesas;
    }
}

// por não ter ainda banco de dados por isso criei esse codigo para armazenar as
// despesas na mnemoria