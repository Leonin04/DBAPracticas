package com.mycompany.practica2modular.api;

import java.util.List;

/**
 * Información descriptiva de un reto disponible en DBA Lab.
 */
public record RetoInfo(long id, String environmentType, List<String> sensorCodes, List<String> actionCodes) {
}
