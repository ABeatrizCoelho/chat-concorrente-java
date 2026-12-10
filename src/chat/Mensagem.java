package chat;

import java.io.Serializable;

public final class Mensagem implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Comando {
        ENTRAR, SAIR, TEXTO
    }

    public static final String TEXTO_SAIR = "##sair##";

    private final Comando comando;
    private final String apelido;
    private final String texto;

    public Mensagem(Comando comando, String apelido, String texto) {
        this.comando = comando;
        this.apelido = apelido;
        this.texto = texto;
    }

    public Comando getComando() {
        return comando;
    }

    public String getApelido() {
        return apelido;
    }

    public String getTexto() {
        return texto;
    }
}
