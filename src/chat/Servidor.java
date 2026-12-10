package chat;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static chat.Log.LOGGER;

public final class Servidor {
    private final List<Participante> participantes = new CopyOnWriteArrayList<>();
    private final ExecutorService pool = Executors.newFixedThreadPool(5);
    private final ExecutorService fofoqueiro = Executors.newSingleThreadExecutor(
            tarefa -> new Thread(tarefa, "fofoqueiro"));

    public static void main(String[] args) throws IOException {
        Log.configurar();
        new Servidor().executar();
    }

    private void executar() {
        try (ServerSocket servidor = new ServerSocket(Conexao.PORTA)) {
            LOGGER.info("Servidor aguardando conexões na porta " + Conexao.PORTA);
            while (true) {
                pool.execute(new Participante(servidor.accept(), participantes, fofoqueiro));
            }
        } catch (IOException e) {
            LOGGER.severe("Falha no servidor: " + e.getMessage());
        } finally {
            for (Runnable tarefa : pool.shutdownNow()) {
                ((Participante) tarefa).fechar();
            }
            participantes.forEach(Participante::fechar);
            fofoqueiro.shutdown();
        }
    }
}
