package chat;

import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

import static chat.Log.LOGGER;
import static chat.Mensagem.Comando;

final class Participante implements Runnable {
    private final Socket socket;
    private final List<Participante> participantes;
    private final Executor fofoqueiro;
    private Conexao conexao;
    private String apelido;

    Participante(Socket socket, List<Participante> participantes, Executor fofoqueiro) {
        this.socket = socket;
        this.participantes = participantes;
        this.fofoqueiro = fofoqueiro;
    }

    @Override
    public void run() {
        LOGGER.fine("Conexão aceita de " + socket.getRemoteSocketAddress());
        try {
            socket.setSoTimeout(Conexao.TEMPO_INICIAL_MS);
            conexao = new Conexao(socket);
            Mensagem entrada = conexao.receber();
            if (entrada.getComando() != Comando.ENTRAR || entrada.getApelido().isBlank()) {
                throw new IOException("Esperava o comando ENTRAR com um apelido.");
            }

            apelido = entrada.getApelido();
            participantes.add(this);
            LOGGER.info("(" + apelido + ") entrou no chat");
            if (Thread.currentThread().isInterrupted()) {
                return;
            }
            socket.setSoTimeout(0);

            while (true) {
                Mensagem recebida = conexao.receber();
                if (recebida.getComando() == Comando.SAIR
                        && Mensagem.TEXTO_SAIR.equals(recebida.getTexto())) {
                    break;
                }
                if (recebida.getComando() != Comando.TEXTO) {
                    throw new IOException("Comando inesperado: " + recebida.getComando());
                }
                Mensagem mensagem = new Mensagem(Comando.TEXTO, apelido, recebida.getTexto());
                fofoqueiro.execute(new ServicoMensagem(participantes, mensagem));
            }
        } catch (EOFException e) {
            LOGGER.fine("Fim da conexão de " + socket.getRemoteSocketAddress());
        } catch (IOException | ClassNotFoundException | RejectedExecutionException e) {
            if (!socket.isClosed()) {
                LOGGER.severe("Falha na conexão de " + socket.getRemoteSocketAddress()
                        + ": " + e.getMessage());
            }
        } finally {
            if (participantes.remove(this)) {
                LOGGER.info("(" + apelido + ") saiu do chat");
            }
            fechar();
        }
    }

    void enviar(Mensagem mensagem) {
        try {
            conexao.enviar(mensagem);
        } catch (IOException e) {
            if (!socket.isClosed()) {
                LOGGER.severe("Falha ao entregar mensagem para (" + apelido + "): " + e.getMessage());
                fechar();
            }
        }
    }

    void fechar() {
        try {
            socket.close();
        } catch (IOException e) {
            LOGGER.severe("Falha ao fechar conexão: " + e.getMessage());
        }
    }
}
