package grupo101.practica3.grid.ui;

import grupo101.practica3.grid.modelo.VistaGrid;
import grupo101.practica3.protocolo.EventoMensaje;
import java.util.function.Consumer;

/** Canal de observación thread-safe hacia la interfaz gráfica de la Práctica 3. */
public interface ObservadorRescate extends Consumer<VistaGrid> {

    /** Publica un evento de mensaje FIPA ACL en el panel de comunicaciones. */
    void registrarMensaje(EventoMensaje evento);

    /** Actualiza la cabecera de progreso aunque no haya cambiado aún el tablero. */
    void actualizarProgreso(String runId, String fase, int renosRecogidos, boolean cabanaHabilitada, String estado);

    /** Notifica que la sesión de rescate ha finalizado. */
    void terminado();
}
