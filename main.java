import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        Cliente cliente = new Cliente("Cliente FIAP", new ContaAcesso("1234"));
        Conta conta = new ContaCorrente(cliente);
        AtmService service = new AtmService(conta);

        Menu menu = new Menu(service, scanner);
        menu.iniciar();

        scanner.close();
    }
}

class Menu {
    private AtmService service;
    private Scanner scanner;

    public Menu(AtmService service, Scanner scanner) {
        this.service = service;
        this.scanner = scanner;
    }

    public void iniciar() {
        autenticar();

        String opcao = "";

        while (!opcao.equals("5")) {
            System.out.println("\n===== FIAP BANK =====");
            System.out.println("[1] Consultar Saldo");
            System.out.println("[2] Fazer Deposito");
            System.out.println("[3] Fazer Saque");
            System.out.println("[4] Historico");
            System.out.println("[5] Sair");
            System.out.print("Escolha: ");

            opcao = scanner.nextLine();

            switch (opcao) {
                case "1":
                    System.out.println("Saldo: " + service.consultarSaldo());
                    break;

                case "2":
                    System.out.print("Valor deposito: ");
                    service.depositar(Dinheiro.deTexto(scanner.nextLine()));
                    System.out.println("Deposito realizado.");
                    break;

                case "3":
                    System.out.print("Valor saque: ");
                    service.sacar(Dinheiro.deTexto(scanner.nextLine()));
                    System.out.println("Saque realizado.");
                    break;

                case "4":
                    service.historico();
                    break;

                case "5":
                    System.out.println("Encerrando...");
                    break;

                default:
                    System.out.println("Opcao invalida.");
            }
        }
    }

    private void autenticar() {
        Boolean autenticado = false;

        while (!autenticado) {
            System.out.print("Senha: ");
            String senha = scanner.nextLine();

            autenticado = service.autenticar(senha);

            if (!autenticado) {
                System.out.println("Senha invalida.");
            }
        }
    }
}

class AtmService {
    private Conta conta;

    public AtmService(Conta conta) {
        this.conta = conta;
    }

    public Boolean autenticar(String senha) {
        return conta.getCliente().getContaAcesso().autenticar(senha);
    }

    public Dinheiro consultarSaldo() {
        return conta.getSaldo();
    }

    public void depositar(Dinheiro valor) {
        conta.depositar(valor);
    }

    public void sacar(Dinheiro valor) {
        conta.sacar(valor);
    }

    public void historico() {
        List<Movimentacao> movimentacoes = conta.getMovimentacoes();

        if (movimentacoes.isEmpty()) {
            System.out.println("Nenhuma movimentacao registrada.");
            return;
        }

        for (Movimentacao movimentacao : movimentacoes) {
            System.out.println(movimentacao);
        }
    }
}

abstract class BaseEntity {
    private UUID id;
    private LocalDate dataCriacao;

    public BaseEntity() {
        this.id = UUID.randomUUID();
        this.dataCriacao = LocalDate.now();
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getDataCriacao() {
        return dataCriacao;
    }
}

class Cliente extends BaseEntity {
    private String nomeCompleto;
    private ContaAcesso contaAcesso;

    public Cliente(String nomeCompleto, ContaAcesso contaAcesso) {
        this.nomeCompleto = nomeCompleto;
        this.contaAcesso = contaAcesso;
    }

    public String getNomeCompleto() {
        return nomeCompleto;
    }

    public ContaAcesso getContaAcesso() {
        return contaAcesso;
    }
}

class ContaAcesso {
    private String senha;

    public ContaAcesso(String senha) {
        this.senha = senha;
    }

    public Boolean autenticar(String senha) {
        return this.senha.equals(senha);
    }
}

class Dinheiro {
    private BigDecimal valor;

    public Dinheiro(BigDecimal valor) {
        if (valor.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Valor nao pode ser negativo.");
        }

        this.valor = valor;
    }

    public static Dinheiro deTexto(String valor) {
        return new Dinheiro(new BigDecimal(valor.replace(",", ".")));
    }

    public BigDecimal getValor() {
        return valor;
    }

    public Dinheiro somar(Dinheiro outro) {
        return new Dinheiro(valor.add(outro.valor));
    }

    public Dinheiro subtrair(Dinheiro outro) {
        BigDecimal resultado = valor.subtract(outro.valor);

        if (resultado.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Saldo insuficiente.");
        }

        return new Dinheiro(resultado);
    }

    public Boolean maiorQueZero() {
        return valor.compareTo(BigDecimal.ZERO) > 0;
    }

    @Override
    public String toString() {
        return "R$ " + valor;
    }
}

enum TipoMovimentacao {
    DEPOSITO,
    SAQUE,
    TAXA,
    RENDIMENTO
}

class Movimentacao {
    private LocalDateTime dataHora;
    private TipoMovimentacao tipo;
    private Dinheiro valor;

    public Movimentacao(TipoMovimentacao tipo, Dinheiro valor) {
        this.dataHora = LocalDateTime.now();
        this.tipo = tipo;
        this.valor = valor;
    }

    @Override
    public String toString() {
        return dataHora + " | " + tipo + " | " + valor;
    }
}

abstract class Conta extends BaseEntity {
    private Cliente cliente;
    private Dinheiro saldo;
    private List<Movimentacao> movimentacoes;

    public Conta(Cliente cliente) {
        this.cliente = cliente;
        this.saldo = Dinheiro.deTexto("0");
        this.movimentacoes = new ArrayList<>();
    }

    public Cliente getCliente() {
        return cliente;
    }

    public Dinheiro getSaldo() {
        return saldo;
    }

    public List<Movimentacao> getMovimentacoes() {
        return movimentacoes;
    }

    public void depositar(Dinheiro valor) {
        validarValor(valor);
        saldo = saldo.somar(valor);
        movimentacoes.add(new Movimentacao(TipoMovimentacao.DEPOSITO, valor));
    }

    public final void sacar(Dinheiro valor) {
        validarValor(valor);
        realizarSaque(valor);
    }

    protected abstract void realizarSaque(Dinheiro valor);

    protected void debitar(Dinheiro valor) {
        saldo = saldo.subtrair(valor);
    }

    protected void registrarMovimentacao(TipoMovimentacao tipo, Dinheiro valor) {
        movimentacoes.add(new Movimentacao(tipo, valor));
    }

    private void validarValor(Dinheiro valor) {
        if (valor == null || !valor.maiorQueZero()) {
            throw new IllegalArgumentException("Valor deve ser maior que zero.");
        }
    }
}

class ContaCorrente extends Conta {
    public ContaCorrente(Cliente cliente) {
        super(cliente);
    }

    @Override
    protected void realizarSaque(Dinheiro valor) {
        debitar(valor);
        registrarMovimentacao(TipoMovimentacao.SAQUE, valor);

        Dinheiro taxa = Dinheiro.deTexto("2");
        debitar(taxa);
        registrarMovimentacao(TipoMovimentacao.TAXA, taxa);
    }
}

class ContaPoupanca extends Conta {
    public ContaPoupanca(Cliente cliente) {
        super(cliente);
    }

    @Override
    protected void realizarSaque(Dinheiro valor) {
        debitar(valor);
        registrarMovimentacao(TipoMovimentacao.SAQUE, valor);
    }

    public void aplicarRendimento() {
        Dinheiro rendimento = Dinheiro.deTexto("10");
        depositar(rendimento);
        registrarMovimentacao(TipoMovimentacao.RENDIMENTO, rendimento);
    }
}