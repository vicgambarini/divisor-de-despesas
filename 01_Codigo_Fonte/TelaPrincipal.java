
import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.Map;
import java.util.List;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;

public class TelaPrincipal extends JFrame {

        private Moradia moradia;
        private DespesaService service;
        private List<String> categorias;
        private int idMoradia;

        private JTextField campoDescricao;
        private JTextField campoValor;

        private JComboBox<String> campoCategoria;
        private JComboBox<Morador> campoPagador;

        private JTable tabelaDespesas;
        private JTable tabelaSaldos;
        private DefaultTableModel modeloDespesas;
        private DefaultTableModel modeloSaldos;
        private final NumberFormat formatoMoeda = NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));
        private final DateTimeFormatter formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        public TelaPrincipal(
                        Moradia moradia,
                        DespesaService service,
                        List<String> categorias,
                        int idMoradia) {

                this.moradia = moradia;
                this.service = service;
                this.categorias = categorias;
                this.idMoradia = idMoradia;

                setTitle("Gestão Financeira - Moradia");
                setSize(800, 500);
                setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                setLocationRelativeTo(null);

                criarInterface();
        }

        private void criarInterface() {

                setLayout(new BorderLayout(10, 10));

                // Painel de cadastro
                JPanel painelCadastro = new JPanel(
                                new GridLayout(5, 2, 5, 5));

                painelCadastro.setBorder(
                                BorderFactory.createTitledBorder("Registrar despesa"));

                campoDescricao = new JTextField();
                campoValor = new JTextField();

                campoCategoria = new JComboBox<>(
                                categorias.toArray(new String[0]));

                campoPagador = new JComboBox<>();

                atualizarMoradores();

                JButton botaoAdicionar = new JButton("Registrar despesa");
                JButton botaoNovoMorador = new JButton("Adicionar residente");
                JButton botaoEditarMorador = new JButton("Editar residente");
                JButton botaoDesativarMorador = new JButton("Desativar residente");
                JButton botaoReativarMorador = new JButton("Reativar residente");
                JButton botaoEditarDespesa = new JButton("Editar despesa");
                JButton botaoExcluirDespesa = new JButton("Excluir despesa");

                painelCadastro.add(new JLabel("Descrição:"));
                painelCadastro.add(campoDescricao);

                painelCadastro.add(new JLabel("Valor (R$):"));
                painelCadastro.add(campoValor);

                painelCadastro.add(new JLabel("Categoria:"));
                painelCadastro.add(campoCategoria);

                painelCadastro.add(new JLabel("Quem pagou?"));
                painelCadastro.add(campoPagador);

                JPanel painelBotoes = new JPanel(new FlowLayout(FlowLayout.LEFT));

                painelBotoes.add(botaoAdicionar);
                painelBotoes.add(botaoNovoMorador);
                painelBotoes.add(botaoEditarMorador);
                painelBotoes.add(botaoDesativarMorador);
                painelBotoes.add(botaoReativarMorador);
                painelBotoes.add(botaoEditarDespesa);
                painelBotoes.add(botaoExcluirDespesa);

                painelCadastro.add(new JLabel(""));
                painelCadastro.add(painelBotoes);

                // Tabela de despesas
                modeloDespesas = new DefaultTableModel(
                                new Object[] { "ID", "Descrição", "Categoria", "Valor", "Pagador", "Data" }, 0) {
                        @Override
                        public boolean isCellEditable(int row, int column) { return false; }
                };
                tabelaDespesas = new JTable(modeloDespesas);
                tabelaDespesas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
                tabelaDespesas.setAutoCreateRowSorter(true);
                JScrollPane scrollDespesas = new JScrollPane(tabelaDespesas);
                scrollDespesas.setBorder(BorderFactory.createTitledBorder("Despesas registradas"));

                // Tabela de saldos
                modeloSaldos = new DefaultTableModel(new Object[] { "Residente", "Situação", "Saldo" }, 0) {
                        @Override
                        public boolean isCellEditable(int row, int column) { return false; }
                };
                tabelaSaldos = new JTable(modeloSaldos);
                tabelaSaldos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
                tabelaSaldos.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
                        @Override
                        public Component getTableCellRendererComponent(JTable table, Object value,
                                        boolean isSelected, boolean hasFocus, int row, int column) {
                                Component c = super.getTableCellRendererComponent(
                                                table, value, isSelected, hasFocus, row, column);
                                if (!isSelected && column == 1) {
                                        String situacao = String.valueOf(table.getValueAt(row, 1));
                                        if ("A receber".equals(situacao)) c.setForeground(new Color(0, 120, 0));
                                        else if ("A pagar".equals(situacao)) c.setForeground(new Color(180, 40, 40));
                                        else c.setForeground(table.getForeground());
                                } else if (!isSelected) {
                                        c.setForeground(table.getForeground());
                                }
                                return c;
                        }
                });
                JScrollPane scrollSaldos = new JScrollPane(tabelaSaldos);
                scrollSaldos.setBorder(BorderFactory.createTitledBorder("Saldo dos residentes"));

                JSplitPane painelResultados = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                                scrollDespesas, scrollSaldos);
                painelResultados.setResizeWeight(0.65);
                painelResultados.setDividerLocation(260);

                add(painelCadastro, BorderLayout.NORTH);
                add(painelResultados, BorderLayout.CENTER);

                // Ações dos botões
                botaoAdicionar.addActionListener(e -> registrar());
                botaoNovoMorador.addActionListener(e -> adicionarMorador());
                botaoEditarMorador.addActionListener(e -> editarMorador());
                botaoDesativarMorador.addActionListener(e -> desativarMorador());
                botaoReativarMorador.addActionListener(e -> reativarMorador());
                botaoEditarDespesa.addActionListener(e -> editarDespesa());
                botaoExcluirDespesa.addActionListener(e -> excluirDespesa());

                atualizarResultado();
        }

        // Atualizar lista de moradores
        private void atualizarMoradores() {

                campoPagador.removeAllItems();

                for (Morador morador : moradia.getMoradores()) {
                        if (morador.isAtivo()) {
                                campoPagador.addItem(morador);
                        }
                }
        }

        // Adicionar morador

        private void adicionarMorador() {

                JTextField campoNome = new JTextField();
                JTextField campoEmail = new JTextField();
                JPasswordField campoSenha = new JPasswordField();

                JPanel painel = new JPanel(new GridLayout(3, 2, 5, 5));

                painel.add(new JLabel("Nome:"));
                painel.add(campoNome);

                painel.add(new JLabel("E-mail:"));
                painel.add(campoEmail);

                painel.add(new JLabel("Senha inicial:"));
                painel.add(campoSenha);

                int opcao = JOptionPane.showConfirmDialog(
                                this,
                                painel,
                                "Adicionar residente",
                                JOptionPane.OK_CANCEL_OPTION,
                                JOptionPane.PLAIN_MESSAGE);

                if (opcao != JOptionPane.OK_OPTION) {
                        return;
                }

                char[] senha = campoSenha.getPassword();

                try {
                        String nome = campoNome.getText().trim();
                        String email = campoEmail.getText().trim();

                        if (nome.isEmpty() || email.isEmpty() || senha.length == 0) {
                                JOptionPane.showMessageDialog(
                                                this,
                                                "Preencha todos os campos.");
                                return;
                        }

                        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                                JOptionPane.showMessageDialog(
                                                this,
                                                "Informe um e-mail válido.");
                                return;
                        }

                        if (senha.length < 8) {
                                JOptionPane.showMessageDialog(
                                                this,
                                                "A senha inicial deve ter pelo menos 8 caracteres.");
                                return;
                        }

                        Morador novoMorador = MoradorDAO.cadastrar(
                                        nome,
                                        email,
                                        senha,
                                        idMoradia);

                        // Atualizar a lista compartilhada
                        moradia.adicionarMorador(novoMorador);

                        // Atualizar o seletor de pagadores
                        atualizarMoradores();

                        // Atualizar despesas e saldos
                        atualizarResultado();

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Residente cadastrado com sucesso!");

                } catch (java.sql.SQLException erro) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Não foi possível cadastrar o residente.\n" +
                                                        "Verifique se o e-mail já está cadastrado.\n\n" +
                                                        erro.getMessage(),
                                        "Erro no cadastro",
                                        JOptionPane.ERROR_MESSAGE);

                } catch (RuntimeException erro) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Erro ao cadastrar residente: " + erro.getMessage(),
                                        "Erro",
                                        JOptionPane.ERROR_MESSAGE);

                } finally {
                        java.util.Arrays.fill(senha, '\0');
                }
        }

        // Selecionar um residente ativo
        private Morador selecionarMorador(String titulo) {
                if (moradia.getMoradores().isEmpty()) {
                        JOptionPane.showMessageDialog(this, "Não existem residentes ativos.");
                        return null;
                }

                JComboBox<Morador> seletor = new JComboBox<>();
                for (Morador morador : moradia.getMoradores()) {
                        if (morador.isAtivo()) seletor.addItem(morador);
                }
                int opcao = JOptionPane.showConfirmDialog(
                                this, seletor, titulo, JOptionPane.OK_CANCEL_OPTION);
                return opcao == JOptionPane.OK_OPTION
                                ? (Morador) seletor.getSelectedItem() : null;
        }

        // Reativar residente desativado anteriormente
        private void reativarMorador() {
                JComboBox<Morador> seletor = new JComboBox<>();
                for (Morador morador : moradia.getMoradores()) {
                        if (!morador.isAtivo()) seletor.addItem(morador);
                }

                if (seletor.getItemCount() == 0) {
                        JOptionPane.showMessageDialog(this, "Não existem residentes desativados para reativar.");
                        return;
                }

                int opcao = JOptionPane.showConfirmDialog(
                                this, seletor, "Selecione o residente para reativar",
                                JOptionPane.OK_CANCEL_OPTION);
                if (opcao != JOptionPane.OK_OPTION) return;

                Morador selecionado = (Morador) seletor.getSelectedItem();
                if (selecionado == null) return;

                int confirmacao = JOptionPane.showConfirmDialog(
                                this,
                                "Reativar " + selecionado.getNome() + "?\n" +
                                "O residente voltará a aparecer na seleção de pagador. " +
                                "O histórico financeiro será preservado.",
                                "Confirmar reativação", JOptionPane.YES_NO_OPTION,
                                JOptionPane.QUESTION_MESSAGE);
                if (confirmacao != JOptionPane.YES_OPTION) return;

                try {
                        MoradorDAO.reativar(selecionado.getId());
                        selecionado.setAtivo(true);
                        atualizarMoradores();
                        atualizarResultado();
                        JOptionPane.showMessageDialog(this, "Residente reativado com sucesso!");
                } catch (java.sql.SQLException erro) {
                        JOptionPane.showMessageDialog(this,
                                        "Não foi possível reativar o residente: " + erro.getMessage(),
                                        "Erro", JOptionPane.ERROR_MESSAGE);
                }
        }

        // Editar nome e e-mail de um residente
        private void editarMorador() {
                Morador selecionado = selecionarMorador("Selecione o residente para editar");
                if (selecionado == null) return;

                JTextField nome = new JTextField(selecionado.getNome());
                JTextField email = new JTextField(selecionado.getEmail());
                JPanel painel = new JPanel(new GridLayout(2, 2, 5, 5));
                painel.add(new JLabel("Nome:")); painel.add(nome);
                painel.add(new JLabel("E-mail:")); painel.add(email);

                int opcao = JOptionPane.showConfirmDialog(
                                this, painel, "Editar residente", JOptionPane.OK_CANCEL_OPTION);
                if (opcao != JOptionPane.OK_OPTION) return;

                String novoNome = nome.getText().trim();
                String novoEmail = email.getText().trim();
                if (novoNome.isEmpty() || novoEmail.isEmpty()
                                || !novoEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                        JOptionPane.showMessageDialog(this, "Informe um nome e um e-mail válido.");
                        return;
                }

                try {
                        MoradorDAO.atualizar(selecionado.getId(), novoNome, novoEmail);
                        selecionado.setNome(novoNome);
                        selecionado.setEmail(novoEmail);
                        atualizarMoradores();
                        atualizarResultado();
                        JOptionPane.showMessageDialog(this, "Residente atualizado com sucesso!");
                } catch (java.sql.SQLException erro) {
                        JOptionPane.showMessageDialog(this,
                                        "Não foi possível atualizar o residente. Verifique se o e-mail já está em uso.\n\n"
                                                        + erro.getMessage(),
                                        "Erro ao atualizar", JOptionPane.ERROR_MESSAGE);
                }
        }

        // Desativar residente sem excluir despesas ou divisões anteriores
        private void desativarMorador() {
                Morador selecionado = selecionarMorador("Selecione o residente para desativar");
                if (selecionado == null) return;

                int confirmacao = JOptionPane.showConfirmDialog(
                                this,
                                "Desativar " + selecionado.getNome() + "?\n"
                                                + "O residente deixará de aparecer como pagador, "
                                                + "mas seu histórico de despesas e saldos será preservado.",
                                "Confirmar desativação", JOptionPane.YES_NO_OPTION,
                                JOptionPane.WARNING_MESSAGE);
                if (confirmacao != JOptionPane.YES_OPTION) return;

                try {
                        MoradorDAO.desativar(selecionado.getId());
                        selecionado.setAtivo(false);
                        atualizarMoradores();
                        atualizarResultado();
                        JOptionPane.showMessageDialog(this, "Residente desativado com sucesso!");
                } catch (java.sql.SQLException erro) {
                        JOptionPane.showMessageDialog(this,
                                        "Não foi possível desativar o residente: " + erro.getMessage(),
                                        "Erro", JOptionPane.ERROR_MESSAGE);
                }
        }

        // Registrar despesa
        private void registrar() {

                try {

                        String descricao = campoDescricao.getText();

                        BigDecimal valor = new BigDecimal(
                                        campoValor.getText().replace(",", "."));

                        String categoria = (String) campoCategoria.getSelectedItem();

                        Morador pagador = (Morador) campoPagador.getSelectedItem();

                        if (descricao.trim().isEmpty()) {
                                JOptionPane.showMessageDialog(
                                                this,
                                                "Informe a descrição da despesa.");
                                return;
                        }

                        if (valor.compareTo(BigDecimal.ZERO) <= 0) {
                                JOptionPane.showMessageDialog(
                                                this,
                                                "O valor deve ser maior que zero.");
                                return;
                        }

                        if (pagador == null) {
                                JOptionPane.showMessageDialog(
                                                this,
                                                "Cadastre um morador primeiro.");
                                return;
                        }

                        Despesa despesa = new Despesa(
                                        service.listarDespesas().size() + 1,
                                        descricao,
                                        categoria,
                                        valor,
                                        pagador);

                        service.registrarDespesa(despesa);

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Despesa registrada com sucesso!");

                        campoDescricao.setText("");
                        campoValor.setText("");

                        atualizarResultado();

                } catch (NumberFormatException erro) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Digite um valor válido.");

                }
        }


        // Escolher uma despesa cadastrada para editar ou excluir
        private Despesa selecionarDespesa() {
                List<Despesa> despesas = service.listarDespesas();
                if (despesas.isEmpty()) {
                        JOptionPane.showMessageDialog(this, "Não existem despesas cadastradas.");
                        return null;
                }
                JComboBox<Despesa> seletor = new JComboBox<>(despesas.toArray(new Despesa[0]));
                int opcao = JOptionPane.showConfirmDialog(
                        this, seletor, "Selecione a despesa", JOptionPane.OK_CANCEL_OPTION);
                return opcao == JOptionPane.OK_OPTION ? (Despesa) seletor.getSelectedItem() : null;
        }

        private void editarDespesa() {
                Despesa existente = selecionarDespesa();
                if (existente == null) return;

                JTextField descricao = new JTextField(existente.getDescricao());
                JTextField valor = new JTextField(existente.getValor().toPlainString());
                JComboBox<String> categoria = new JComboBox<>(categorias.toArray(new String[0]));
                categoria.setSelectedItem(existente.getCategoria());
                JComboBox<Morador> pagador = new JComboBox<>();
                for (Morador morador : moradia.getMoradores()) {
                        if (morador.isAtivo()
                                        || morador.getId() == existente.getPagador().getId()) {
                                pagador.addItem(morador);
                        }
                }
                for (int i = 0; i < pagador.getItemCount(); i++) {
                        if (pagador.getItemAt(i).getId() == existente.getPagador().getId()) {
                                pagador.setSelectedIndex(i);
                                break;
                        }
                }

                JPanel painel = new JPanel(new GridLayout(4, 2, 5, 5));
                painel.add(new JLabel("Descrição:")); painel.add(descricao);
                painel.add(new JLabel("Valor (R$):")); painel.add(valor);
                painel.add(new JLabel("Categoria:")); painel.add(categoria);
                painel.add(new JLabel("Pagador:")); painel.add(pagador);

                int opcao = JOptionPane.showConfirmDialog(
                        this, painel, "Editar despesa", JOptionPane.OK_CANCEL_OPTION);
                if (opcao != JOptionPane.OK_OPTION) return;

                try {
                        String novaDescricao = descricao.getText().trim();
                        BigDecimal novoValor = new BigDecimal(valor.getText().trim().replace(",", "."));
                        String novaCategoria = (String) categoria.getSelectedItem();
                        Morador novoPagador = (Morador) pagador.getSelectedItem();
                        if (novaDescricao.isEmpty() || novoValor.compareTo(BigDecimal.ZERO) <= 0
                                || novaCategoria == null || novoPagador == null) {
                                JOptionPane.showMessageDialog(this, "Preencha os campos corretamente e use um valor maior que zero.");
                                return;
                        }
                        Despesa atualizada = new Despesa(
                                existente.getId(), novaDescricao, novaCategoria,
                                novoValor, novoPagador, existente.getData());
                        service.atualizarDespesa(atualizada);
                        atualizarResultado();
                        JOptionPane.showMessageDialog(this, "Despesa atualizada com sucesso!");
                } catch (NumberFormatException erro) {
                        JOptionPane.showMessageDialog(this, "Digite um valor válido.");
                } catch (RuntimeException erro) {
                        JOptionPane.showMessageDialog(this, "Erro ao atualizar despesa: " + erro.getMessage(),
                                "Erro", JOptionPane.ERROR_MESSAGE);
                }
        }

        private void excluirDespesa() {
                Despesa selecionada = selecionarDespesa();
                if (selecionada == null) return;
                int confirmacao = JOptionPane.showConfirmDialog(
                        this,
                        "Deseja realmente excluir a despesa '" + selecionada.getDescricao() + "'?\n"
                                + "As divisões associadas também serão excluídas.",
                        "Confirmar exclusão", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (confirmacao != JOptionPane.YES_OPTION) return;
                try {
                        service.excluirDespesa(selecionada.getId());
                        atualizarResultado();
                        JOptionPane.showMessageDialog(this, "Despesa excluída com sucesso!");
                } catch (RuntimeException erro) {
                        JOptionPane.showMessageDialog(this, "Erro ao excluir despesa: " + erro.getMessage(),
                                "Erro", JOptionPane.ERROR_MESSAGE);
                }
        }

        // Atualizar as tabelas de despesas e saldos
        private void atualizarResultado() {
                modeloDespesas.setRowCount(0);
                for (Despesa despesa : service.listarDespesas()) {
                        modeloDespesas.addRow(new Object[] {
                                despesa.getId(),
                                despesa.getDescricao(),
                                despesa.getCategoria(),
                                formatoMoeda.format(despesa.getValor()),
                                despesa.getPagador().getNome(),
                                despesa.getData().format(formatoData)
                        });
                }

                modeloSaldos.setRowCount(0);
                Map<Morador, BigDecimal> saldos = service.calcularSaldos();
                for (Map.Entry<Morador, BigDecimal> entrada : saldos.entrySet()) {
                        BigDecimal saldo = entrada.getValue();
                        String situacao = saldo.compareTo(BigDecimal.ZERO) > 0
                                        ? "A receber"
                                        : saldo.compareTo(BigDecimal.ZERO) < 0 ? "A pagar" : "Quitado";
                        String nome = entrada.getKey().getNome()
                                        + (entrada.getKey().isAtivo() ? "" : " (inativo)");
                        modeloSaldos.addRow(new Object[] {
                                nome, situacao, formatoMoeda.format(saldo)
                        });
                }
        }

}
