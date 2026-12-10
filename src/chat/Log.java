package chat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.ConsoleHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

final class Log {
    static final DateTimeFormatter DATA_HORA = DateTimeFormatter
            .ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());
    static final Logger LOGGER = Logger.getLogger("chat");

    static void configurar() throws java.io.UnsupportedEncodingException {
        Level nivel = Level.parse(System.getProperty("chat.log", "INFO"));
        ConsoleHandler console = new ConsoleHandler();
        console.setEncoding(StandardCharsets.UTF_8.name());
        console.setLevel(nivel);
        console.setFormatter(new Formatter() {
            @Override
            public String format(LogRecord registro) {
                return "%s %s %s%n".formatted(
                        DATA_HORA.format(Instant.ofEpochMilli(registro.getMillis())),
                        registro.getLevel().getName(), formatMessage(registro));
            }
        });
        LOGGER.setUseParentHandlers(false);
        LOGGER.setLevel(nivel);
        LOGGER.addHandler(console);
    }
}
