package grupo101.practica3.protocolo;

import grupo101.practica3.grid.modelo.Posicion;
import grupo101.practica3.grid.modelo.TipoObjetivo;
import java.util.Optional;

/**
 * Batería de pruebas locales del protocolo FIPA: reglas de traducción de LenguajeSanta,
 * constructores/parsers de ProtocoloRescate y serialización de ObjetivoMensaje.
 */
public class ProtocoloTest {

    /** Ejecuta todas las pruebas del paquete protocolo/ y muestra el resultado por consola. */
    public static void main(String[] args) {
        probarLenguajeSanta();
        probarProtocoloRescate();
        probarObjetivoMensaje();
        System.out.println("[OK] Todas las pruebas de protocolo/ han pasado correctamente.");
    }

    /** Verifica envoltorios, validaciones de mayúsculas/tildes y traducción bidireccional. */
    private static void probarLenguajeSanta() {
        String original = LenguajeSanta.envolverGenZ("I volunteer.");
        asegurar("Bro I volunteer. En Plan".equals(original), "Debe generar 'Bro I volunteer. En Plan'");

        Optional<String> paraSanta = LenguajeSanta.traducir(original);
        asegurar(paraSanta.isPresent() && "Rakas Joulupukki I volunteer. Kiitos".equals(paraSanta.get()),
                "Debe traducir Gen Z -> Para Santa conservando el cuerpo");
        asegurar(LenguajeSanta.esMensajeParaSanta(paraSanta.get()), "Debe reconocerse como mensaje para Santa");

        Optional<String> cuerpoParaSanta = LenguajeSanta.extraerCuerpoParaSanta(paraSanta.get());
        asegurar(cuerpoParaSanta.isPresent() && "I volunteer.".equals(cuerpoParaSanta.get()),
                "Debe extraer el cuerpo dirigido a Santa");

        String deSanta = LenguajeSanta.envolverDeSanta("Accepted runId=123.");
        asegurar("Hyvää joulua Accepted runId=123. Nähdään pian".equals(deSanta),
                "Debe respetar mayúsculas y tildes de Santa");
        asegurar(LenguajeSanta.esMensajeDeSanta(deSanta), "Debe reconocerse como mensaje de Santa");

        Optional<String> paraBuscador = LenguajeSanta.traducir(deSanta);
        asegurar(paraBuscador.isPresent() && "Bro Accepted runId=123. En Plan".equals(paraBuscador.get()),
                "Debe traducir De Santa -> Gen Z conservando el cuerpo");

        asegurar(LenguajeSanta.esDespedidaSanta("HoHoHo!"), "Debe reconocer 'HoHoHo!' exacto");
        asegurar(!LenguajeSanta.esDespedidaSanta("hohoho!"), "Debe respetar mayúsculas en 'HoHoHo!'");

        // Formatos inválidos que deben rechazarse
        asegurar(LenguajeSanta.traducir("bro I volunteer. en plan").isEmpty(),
                "Debe rechazar minúsculas en marcadores Gen Z");
        asegurar(LenguajeSanta.traducir("Hyvaa joulua Accepted runId=123. Nahdaan pian").isEmpty(),
                "Debe rechazar ausencia de tildes en finlandés");
        asegurar(LenguajeSanta.traducir("Bro    En Plan").isEmpty(),
                "Debe rechazar cuerpo vacío");
        asegurar(LenguajeSanta.traducir("Rakas Joulupukki I volunteer. Kiitos").isEmpty(),
                "El elfo solo traduce entradas Gen Z o De Santa");
    }

    /** Verifica conversation-ids, cuerpos de mensajes y extracción clave-valor. */
    private static void probarProtocoloRescate() {
        asegurar("santa-mision-1".equals(ProtocoloRescate.conversacionSanta(1)),
                "Debe generar conversation-id santa-mision-1");
        asegurar(ProtocoloRescate.esConversacionSanta("santa-mision-3"),
                "Debe reconocer conversation-id de Santa");

        String aceptado = ProtocoloRescate.cuerpoAceptado("run-123");
        asegurar(ProtocoloRescate.esCuerpoAceptado(aceptado), "Debe detectar cuerpo Accepted");
        Optional<String> runId = ProtocoloRescate.extraerParametro("Accepted runId=123.", "runId");
        asegurar(runId.isPresent() && "123".equals(runId.get()),
                "Debe extraer runId limpiando un posible punto final");

        String rechazado = ProtocoloRescate.cuerpoRechazado("RESCUE CANDIDATE REJECTED", true);
        asegurar(ProtocoloRescate.esCuerpoRechazado(rechazado), "Debe detectar cuerpo Rejected");
        Optional<String> motivo = ProtocoloRescate.extraerParametro(rechazado, "reason");
        Optional<Boolean> retry = ProtocoloRescate.extraerBooleano(rechazado, "retry");
        asegurar(motivo.isPresent() && "RESCUE_CANDIDATE_REJECTED".equals(motivo.get()),
                "Debe normalizar espacios del motivo");
        asegurar(retry.isPresent() && retry.get(), "Debe extraer retry=true");

        String inicioRudolph = ProtocoloRescate.cuerpoIniciarRudolph("run-123");
        asegurar(ProtocoloRescate.esCuerpoIniciarRudolph(inicioRudolph), "Debe detectar Start");
        asegurar("run-123".equals(ProtocoloRescate.extraerParametro(inicioRudolph, "runId").orElse("")),
                "Debe extraer runId de Start");

        String llegada = ProtocoloRescate.cuerpoLlegadaReno(5);
        asegurar(ProtocoloRescate.esCuerpoLlegadaReno(llegada), "Debe detectar Arrived");
        asegurar(Integer.valueOf(5).equals(ProtocoloRescate.extraerEntero(llegada, "objectiveId").orElse(-1)),
                "Debe extraer objectiveId=5");

        asegurar(ProtocoloRescate.esCuerpoBuscoVoluntario(ProtocoloRescate.CUERPO_BUSCO_VOLUNTARIO),
                "Debe detectar Need volunteer.");
        asegurar(ProtocoloRescate.esCuerpoVoluntario(ProtocoloRescate.CUERPO_ME_OFREZCO),
                "Debe detectar I volunteer.");
        asegurar(ProtocoloRescate.esCuerpoEntrega(ProtocoloRescate.CUERPO_ENTREGA),
                "Debe detectar Delivered.");
        asegurar(ProtocoloRescate.esCuerpoFin(ProtocoloRescate.CUERPO_FIN),
                "Debe detectar FIN");
    }

    /** Verifica serialización y parseo de objetivos REINDEER y CABIN. */
    private static void probarObjetivoMensaje() {
        ObjetivoMensaje reno = new ObjetivoMensaje(TipoObjetivo.RENO, 3, new Posicion(12, 45));
        String serializadoReno = reno.formatear();
        asegurar("REINDEER id=3 x=12 y=45".equals(serializadoReno), "Debe formatear REINDEER");

        Optional<ObjetivoMensaje> parseadoReno = ObjetivoMensaje.parsear(serializadoReno);
        asegurar(parseadoReno.isPresent() && parseadoReno.get().equals(reno),
                "Debe reconstruir exactamente el ObjetivoMensaje de reno");

        ObjetivoMensaje cabana = new ObjetivoMensaje(TipoObjetivo.CABANA, 9, new Posicion(0, 7));
        String serializadoCabana = cabana.formatear();
        asegurar("CABIN id=9 x=0 y=7".equals(serializadoCabana), "Debe formatear CABIN");

        Optional<ObjetivoMensaje> parseadoCabana = ObjetivoMensaje.parsear(serializadoCabana);
        asegurar(parseadoCabana.isPresent() && parseadoCabana.get().esCabana(),
                "Debe reconstruir el ObjetivoMensaje de cabaña");

        asegurar(ObjetivoMensaje.parsear("REINDEER id=3 x=abc y=7").isEmpty(),
                "Debe rechazar coordenadas no numéricas");
        asegurar(ObjetivoMensaje.parsear("UNKNOWN id=1 x=2 y=3").isEmpty(),
                "Debe rechazar tipos desconocidos");
    }

    /** Comprueba una condición lanzando AssertionError si falla. */
    private static void asegurar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("Fallo de prueba: " + mensaje);
        }
    }
}
