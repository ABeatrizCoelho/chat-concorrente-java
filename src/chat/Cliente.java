package chat;

import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.EOFException;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Instant;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import static chat.Log.LOGGER;
import static chat.Mensagem.Comando;

public final class Cliente {
    private final String apelido;
    private final BlockingQueue<Mensagem> pendentes = new LinkedBlockingQueue<>();
    private final JFrame janela;
    private final JTextArea historico = new JTextArea(16, 48);

    private Cliente(String servidor, String apelido) {
        this.apelido = apelido;
        janela = new JFrame("Chat - " + apelido + " @ " + servidor);
        janela.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        janela.setLocationByPlatform(true);
        janela.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                solicitarSaida();
            }
        });

        historico.setEditable(false);
        historico.setLineWrap(true);
        historico.setWrapStyleWord(true);

        JTextField texto = new JTextField();
        JButton enviar = new JButton("Enviar");
        texto.addActionListener(evento -> enviarTexto(texto));
        enviar.addActionListener(evento -> enviarTexto(texto));
        JPanel composicao = new JPanel(new BorderLayout(8, 0));
        composicao.add(texto, BorderLayout.CENTER);
        composicao.add(enviar, BorderLayout.EAST);

        JPanel painel = new JPanel(new BorderLayout(0, 8));
        painel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        painel.add(new JScrollPane(historico), BorderLayout.CENTER);
        painel.add(composicao, BorderLayout.SOUTH);
        janela.setContentPane(painel);
        janela.pack();
        janela.setVisible(true);
        texto.requestFocusInWindow();
    }

    public static void main(String[] args) throws IOException {
        Log.configurar();
        if (args.length != 2 || args[0].isBlank() || args[1].isBlank()) {
            LOGGER.severe("Uso: java -jar Cliente.jar <IP-do-servidor> <apelido>");
            return;
        }
        String servidor = args[0];
        String apelido = args[1].strip();
        new Thread(() -> comunicar(servidor, apelido), "envio-cliente").start();
    }

    private static void comunicar(String servidor, String apelido) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(servidor, Conexao.PORTA), Conexao.TEMPO_INICIAL_MS);
            socket.setSoTimeout(Conexao.TEMPO_INICIAL_MS);
            Conexao conexao = new Conexao(socket);
            conexao.enviar(new Mensagem(Comando.ENTRAR, apelido, ""));
            socket.setSoTimeout(0);
            LOGGER.info("Conectado a " + servidor + " como (" + apelido + ")");

            // A rede usa threads próprias. A janela existe e é atualizada na thread do Swing.
            FutureTask<Cliente> abrirJanela = new FutureTask<>(() -> new Cliente(servidor, apelido));
            SwingUtilities.invokeLater(abrirJanela);
            Cliente cliente = abrirJanela.get();
            Thread emissor = Thread.currentThread();
            Thread receptor = new Thread(() -> cliente.receber(conexao, socket, emissor),
                    "recepcao-cliente");
            receptor.start();
            try {
                cliente.enviarPendentes(conexao);
            } finally {
                SwingUtilities.invokeLater(cliente.janela::dispose);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | ExecutionException e) {
            LOGGER.severe("Falha no cliente: " + e.getMessage());
        }
    }

    private void enviarTexto(JTextField campo) {
        String texto = campo.getText();
        if (Mensagem.TEXTO_SAIR.equals(texto)) {
            solicitarSaida();
        } else if (!texto.isBlank()) {
            pendentes.add(new Mensagem(Comando.TEXTO, apelido, texto));
            campo.setText("");
        }
        campo.requestFocusInWindow();
    }

    private void solicitarSaida() {
        janela.setVisible(false);
        pendentes.add(new Mensagem(Comando.SAIR, apelido, Mensagem.TEXTO_SAIR));
    }

    private void enviarPendentes(Conexao conexao) throws IOException, InterruptedException {
        Mensagem mensagem;
        do {
            mensagem = pendentes.take();
            conexao.enviar(mensagem);
            if (mensagem.getComando() == Comando.TEXTO) {
                LOGGER.fine(() -> "Mensagem de (" + apelido + ") enviada ao servidor");
            }
        } while (mensagem.getComando() != Comando.SAIR);
        LOGGER.info("Comando de saída enviado ao servidor");
    }

    private void receber(Conexao conexao, Socket socket, Thread emissor) {
        try {
            while (true) {
                Mensagem mensagem = conexao.receber();
                Instant horario = Instant.now();
                SwingUtilities.invokeLater(() -> acrescentar(mensagem, horario));
            }
        } catch (EOFException e) {
            LOGGER.info("Conexão encerrada pelo servidor");
        } catch (IOException | ClassNotFoundException e) {
            if (!socket.isClosed()) {
                LOGGER.severe("Falha ao receber mensagem: " + e.getMessage());
            }
        } finally {
            try {
                socket.close();
            } catch (IOException e) {
                LOGGER.severe("Falha ao fechar conexão: " + e.getMessage());
            }
            emissor.interrupt();
        }
    }

    private void acrescentar(Mensagem mensagem, Instant horario) {
        if (mensagem.getComando() == Comando.TEXTO) {
            historico.append("%s (%s) - %s%n".formatted(
                    Log.DATA_HORA.format(horario), mensagem.getApelido(), mensagem.getTexto()));
            historico.setCaretPosition(historico.getDocument().getLength());
        }
    }
}
