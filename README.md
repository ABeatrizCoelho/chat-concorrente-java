# Chat com Java Sockets

## Executar

Use Java 17 ou mais recente. Abra um terminal na pasta do projeto e inicie o servidor. A porta do chat é TCP 50123.

```powershell
java -jar Servidor.jar
```

Em dois outros terminais, abra os clientes. Para executar em outra máquina da rede, troque `127.0.0.1` pelo IP do servidor. Use aspas se o apelido tiver espaços.

```powershell
java -jar Cliente.jar 127.0.0.1 Ana
java -jar Cliente.jar 127.0.0.1 Bruno
```

Digite uma mensagem e pressione **Enter** ou clique em **Enviar**. A mensagem aparece em todas as janelas conectadas, inclusive na de quem enviou. Feche a janela ou envie `##sair##` para encerrar o cliente e liberar uma vaga no servidor. Para parar o servidor, pressione **Ctrl+C** no terminal dele.

## Logs

O nível padrão é `INFO`, que mostra as conexões, entradas e saídas. Para demonstrar as mensagens processadas pelo fofoqueiro, inicie o servidor com o nível `FINE`. O cliente aceita a mesma propriedade antes de `-jar`.

```powershell
java "-Dchat.log=FINE" -jar Servidor.jar
```

O servidor registra cada mensagem no formato `27/04/2021 22:50 FINE (Ana) - Olá`. Falhas são registradas como `SEVERE`, nível de erro de `java.util.logging`. Para ver um exemplo de `SEVERE`, tente iniciar outro servidor no mesmo computador enquanto a porta 50123 já estiver em uso.

## Código e empacotamento

| Classe | Responsabilidade |
| --- | --- |
| `Servidor` | Escuta na porta 50123, guarda os participantes em uma lista e submete cada conexão a um pool fixo de cinco threads. |
| `Participante` | Recebe as mensagens de um cliente, envia as tarefas ao fofoqueiro e remove o participante ao encerrar a conexão. |
| `Mensagem` | DTO serializável com comando (`ENTRAR`, `SAIR` ou `TEXTO`), apelido e texto. |
| `ServicoMensagem` | Executa no fofoqueiro, entrega a mensagem a todos os participantes e registra o conteúdo em `FINE`. |
| `Cliente` | Recebe IP e apelido por argumentos, exibe a janela Swing e envia o comando de saída ao fechá-la. |

O fofoqueiro é um executor de uma única thread. Ele percorre um retrato da lista `CopyOnWriteArrayList` a cada tarefa, permitindo que os participantes entrem ou saiam durante o envio. Cada cliente tem uma única thread de escrita no servidor, o próprio fofoqueiro.

Para gerar novamente `Servidor.jar` e `Cliente.jar` a partir de `src/chat`, instale um JDK 17 ou mais recente com `javac` disponível no PATH e execute no PowerShell.

```powershell
.\build.ps1
```
