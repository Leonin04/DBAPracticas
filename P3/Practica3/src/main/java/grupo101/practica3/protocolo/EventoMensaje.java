package grupo101.practica3.protocolo;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** Evento de comunicación FIPA ACL para mostrar en la traza en tiempo real de la UI. */
public record EventoMensaje(
        String hora,
        String emisor,
        String receptor,
        String performativa,
        String conversationId,
        String contenido) {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    public EventoMensaje {
        hora = Objects.requireNonNullElseGet(hora, () -> LocalTime.now().format(FORMATO_HORA));
        emisor = Objects.requireNonNullElse(emisor, "?");
        receptor = Objects.requireNonNullElse(receptor, "?");
        performativa = Objects.requireNonNullElse(performativa, "ACL");
        conversationId = Objects.requireNonNullElse(conversationId, "");
        contenido = Objects.requireNonNullElse(contenido, "");
    }

    /** Crea un evento sellado con la hora actual. */
    public static EventoMensaje ahora(String emisor, String receptor, String performativa,
            String conversationId, String contenido) {
        return new EventoMensaje(LocalTime.now().format(FORMATO_HORA),
                emisor, receptor, performativa, conversationId, contenido);
    }
}
