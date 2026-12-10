package chat;

import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

final class Conexao {
    static final int PORTA = 50123;
    static final int TEMPO_INICIAL_MS = 10000;

    private final ObjectInputStream entrada;
    private final ObjectOutputStream saida;

    Conexao(Socket socket) throws IOException {
        // Os dois lados enviam o cabeçalho antes de esperar pelo cabeçalho remoto.
        saida = new ObjectOutputStream(socket.getOutputStream());
        saida.flush();
        entrada = new ObjectInputStream(socket.getInputStream());
        entrada.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                "maxdepth=4;maxarray=0;chat.Mensagem;chat.Mensagem$Comando;"
                        + "java.lang.Enum;java.lang.String;!*"));
    }

    Mensagem receber() throws IOException, ClassNotFoundException {
        Object objeto = entrada.readObject();
        if (objeto instanceof Mensagem mensagem
                && mensagem.getComando() != null
                && mensagem.getApelido() != null
                && mensagem.getTexto() != null) {
            return mensagem;
        }
        throw new IOException("Foi recebido um objeto que não é uma mensagem válida.");
    }

    void enviar(Mensagem mensagem) throws IOException {
        // Limpa as referências mantidas pelo stream durante uma conversa longa.
        saida.reset();
        saida.writeObject(mensagem);
        saida.flush();
    }
}
