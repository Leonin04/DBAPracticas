package grupo101.practica3.grid.modelo;

import java.util.List;
import java.util.Set;

/** Instantánea del turno en la misión de rescate, apta para su lectura desde otro hilo. */
public record VistaGrid(
        Posicion posicion,
        Posicion objetivo,
        TipoObjetivo tipoObjetivo,
        Integer idObjetivo,
        List<Posicion> renosRecogidos,
        Set<Posicion> libres,
        Set<Posicion> bloqueadas,
        Set<Posicion> visitadas,
        int movimientos,
        Integer energia,
        DireccionGrid siguiente,
        String modo,
        String fase,
        String runId,
        String estado) {

    public VistaGrid {
        if (tipoObjetivo == null) {
            tipoObjetivo = TipoObjetivo.NINGUNO;
        }
        if (renosRecogidos == null) {
            renosRecogidos = List.of();
        } else {
            renosRecogidos = List.copyOf(renosRecogidos);
        }
        if (libres == null) {
            libres = Set.of();
        } else {
            libres = Set.copyOf(libres);
        }
        if (bloqueadas == null) {
            bloqueadas = Set.of();
        } else {
            bloqueadas = Set.copyOf(bloqueadas);
        }
        if (visitadas == null) {
            visitadas = Set.of();
        } else {
            visitadas = Set.copyOf(visitadas);
        }
    }

    /** Constructor de compatibilidad para vistas simples de un único objetivo. */
    public VistaGrid(Posicion posicion, Posicion objetivo, Set<Posicion> libres,
            Set<Posicion> bloqueadas, Set<Posicion> visitadas, int movimientos,
            Integer energia, DireccionGrid siguiente, String modo, String estado) {
        this(posicion, objetivo,
                objetivo != null ? TipoObjetivo.RENO : TipoObjetivo.NINGUNO,
                null, List.of(), libres, bloqueadas, visitadas, movimientos, energia,
                siguiente, modo, "Navegación", null, estado);
    }
}
