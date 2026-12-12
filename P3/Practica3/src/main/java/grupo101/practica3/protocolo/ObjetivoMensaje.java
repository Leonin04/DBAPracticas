package grupo101.practica3.protocolo;

import grupo101.practica3.grid.modelo.Posicion;
import grupo101.practica3.grid.modelo.TipoObjetivo;
import java.util.Optional;

/**
 * Representa un destino comunicado por Rudolph al Buscador mediante mensajes ACL
 * (un reno pendiente o la cabaña final de Santa).
 */
public record ObjetivoMensaje(TipoObjetivo tipo, int id, Posicion posicion) {

    public static final String TIPO_RENO = "REINDEER";
    public static final String TIPO_CABANA = "CABIN";

    public ObjetivoMensaje {
        if (tipo != TipoObjetivo.RENO && tipo != TipoObjetivo.CABANA) {
            throw new IllegalArgumentException("Tipo de objetivo no válido para mensaje: " + tipo);
        }
        if (posicion == null) {
            throw new IllegalArgumentException("La posición del objetivo no puede ser nula");
        }
    }

    /** Indica si el objetivo corresponde a un reno por recoger. */
    public boolean esReno() {
        return tipo == TipoObjetivo.RENO;
    }

    /** Indica si el objetivo corresponde a la cabaña final. */
    public boolean esCabana() {
        return tipo == TipoObjetivo.CABANA;
    }

    /** Serializa el objetivo en formato clave-valor legible para el cuerpo del ACL. */
    public String formatear() {
        String etiqueta = esReno() ? TIPO_RENO : TIPO_CABANA;
        return etiqueta + " id=" + id + " x=" + posicion.x() + " y=" + posicion.y();
    }

    /**
     * Parsea una cadena con formato "REINDEER id=... x=... y=..." o "CABIN id=... x=... y=...".
     */
    public static Optional<ObjetivoMensaje> parsear(String contenido) {
        Optional<ObjetivoMensaje> resultado = Optional.empty();

        if (contenido != null) {
            String texto = contenido.trim();
            TipoObjetivo tipo = null;

            if (texto.startsWith(TIPO_RENO + " ")) {
                tipo = TipoObjetivo.RENO;
            } else if (texto.startsWith(TIPO_CABANA + " ")) {
                tipo = TipoObjetivo.CABANA;
            }

            if (tipo != null) {
                Optional<Integer> id = ProtocoloRescate.extraerEntero(texto, "id");
                Optional<Integer> x = ProtocoloRescate.extraerEntero(texto, "x");
                Optional<Integer> y = ProtocoloRescate.extraerEntero(texto, "y");

                if (id.isPresent() && x.isPresent() && y.isPresent()) {
                    resultado = Optional.of(new ObjetivoMensaje(tipo, id.get(), new Posicion(x.get(), y.get())));
                }
            }
        }

        return resultado;
    }
}
