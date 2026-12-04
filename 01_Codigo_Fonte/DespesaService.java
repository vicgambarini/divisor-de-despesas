
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DespesaService {

    private DespesaRepository repository;
    private Moradia moradia;

    public DespesaService(
            DespesaRepository repository,
            Moradia moradia) {

        this.repository = repository;
        this.moradia = moradia;
    }

    // Registrar uma despesa
    public void registrarDespesa(Despesa despesa) {
        repository.salvar(despesa);
    }

    // Atualizar uma despesa existente
    public void atualizarDespesa(Despesa despesa) {
        repository.atualizar(despesa);
    }

    // Excluir uma despesa e suas divisões
    public void excluirDespesa(int idDespesa) {
        repository.excluir(idDespesa);
    }

    // Calcular o saldo usando as divisões salvas no banco
    public Map<Morador, BigDecimal> calcularSaldos() {

        Map<Morador, BigDecimal> saldos = new LinkedHashMap<>();

        List<Morador> moradores = moradia.getMoradores();

        // Inicializar o saldo de todos os moradores
        for (Morador morador : moradores) {
            saldos.put(morador, BigDecimal.ZERO);
        }

        List<Despesa> despesas = repository.listarTodas();

        // Consultar as divisões reais de cada despesa
        Map<Integer, Map<Integer, BigDecimal>> divisoes =
                repository.listarDivisoes();

        // Percorrer todas as despesas
        for (Despesa despesa : despesas) {

            Map<Integer, BigDecimal> valoresDevidos =
                    divisoes.get(despesa.getId());

            if (valoresDevidos == null || valoresDevidos.isEmpty()) {
                throw new IllegalStateException(
                    "Não existem divisões cadastradas para a despesa: "
                    + despesa.getDescricao()
                );
            }

            // Encontrar o pagador na lista de moradores
            Morador pagador = null;

            for (Morador morador : moradores) {
                if (morador.getId() == despesa.getPagador().getId()) {
                    pagador = morador;
                    break;
                }
            }

            if (pagador == null) {
                throw new IllegalStateException(
                    "O pagador não pertence a esta moradia."
                );
            }

            // Validar e somar todas as divisões cadastradas
            BigDecimal totalDevido = BigDecimal.ZERO;

            for (Map.Entry<Integer, BigDecimal> divisao
                    : valoresDevidos.entrySet()) {

                totalDevido = totalDevido.add(divisao.getValue());
            }

            // Verificar se a soma das divisões corresponde
            // ao valor total da despesa
            if (totalDevido.compareTo(despesa.getValor()) != 0) {
                throw new IllegalStateException(
                    "A soma das divisões não corresponde ao valor "
                    + "da despesa: " + despesa.getDescricao()
                );
            }

            // Creditar o valor integral a quem pagou
            saldos.put(
                pagador,
                saldos.get(pagador).add(despesa.getValor())
            );

            // Descontar somente dos moradores que participaram
            // da divisão original da despesa
            for (Map.Entry<Integer, BigDecimal> divisao
                    : valoresDevidos.entrySet()) {

                int idMorador = divisao.getKey();
                BigDecimal valorDevido = divisao.getValue();

                for (Morador morador : moradores) {

                    if (morador.getId() == idMorador) {

                        saldos.put(
                            morador,
                            saldos.get(morador).subtract(valorDevido)
                        );

                        break;
                    }
                }
            }
        }

        return saldos;
    }

    // Consultar despesas
    public List<Despesa> listarDespesas() {
        return repository.listarTodas();
    }
}
