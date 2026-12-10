package chat;

import java.util.List;

import static chat.Log.LOGGER;

final class ServicoMensagem implements Runnable {
    private final List<Participante> participantes;
    private final Mensagem mensagem;

    ServicoMensagem(List<Participante> participantes, Mensagem mensagem) {
        this.participantes = participantes;
        this.mensagem = mensagem;
    }

    @Override
    public void run() {
        // A lista fornece um iterador sobre uma cópia estável, sem travar a lista durante o envio.
        for (Participante participante : participantes) {
            participante.enviar(mensagem);
        }
        LOGGER.fine(() -> "(" + mensagem.getApelido() + ") - " + mensagem.getTexto());
    }
}
