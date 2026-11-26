export interface LimitesTermostato {
  readonly lower: number;
  readonly upper: number;
}

export interface MuestraTermostato {
  readonly temperatura: number;
  readonly enfriando: boolean;
}

export interface VistaTermostatoSim {
  readonly paso: number;
  readonly temperatura: number;
  readonly objetivo: number;
  readonly limites: LimitesTermostato;
  readonly enfriando: boolean;
  readonly historial: readonly MuestraTermostato[];
  readonly estado: string;
  readonly zona: "MARGEN_SUPERIOR" | "ZONA_CENTRAL" | "MARGEN_INFERIOR";
}

const FACTOR_MARGEN_SEGURIDAD = 0.2;

export function calcularMargen(limites: LimitesTermostato): number {
  return (limites.upper - limites.lower) * FACTOR_MARGEN_SEGURIDAD;
}

export function debeEnfriar(
  temperatura: number,
  limites: LimitesTermostato,
  target: number
): boolean {
  const margen = calcularMargen(limites);
  if (temperatura >= limites.upper - margen) {
    return true;
  }
  if (temperatura <= limites.lower + margen) {
    return false;
  }
  return temperatura > target;
}

export function clasificarZona(
  temperatura: number,
  limites: LimitesTermostato
): VistaTermostatoSim["zona"] {
  const margen = calcularMargen(limites);
  if (temperatura >= limites.upper - margen) {
    return "MARGEN_SUPERIOR";
  }
  if (temperatura <= limites.lower + margen) {
    return "MARGEN_INFERIOR";
  }
  return "ZONA_CENTRAL";
}

export const THERMOSTAT_LIMITS: LimitesTermostato = { lower: 15.0, upper: 25.0 };
export const THERMOSTAT_TARGET = 20.0;
export const THERMOSTAT_MARGIN = calcularMargen(THERMOSTAT_LIMITS); // 2.0 °C

// Perturbaciones externas por paso (diseñadas para mostrar las 3 zonas de decisión reales)
const TEMPERATURA_INICIAL = 22.6;
const PERTURBACIONES = [
  1.9, // sube al margen superior (>= 23 °C)
  0.1,
  -0.5,
  -0.7,
  -2.3, // perturbación fría que baja hacia el margen inferior
  -1.6, // entra en margen inferior (<= 17 °C)
  0.2,
  0.6,
  0.7,
  0.6,
  0.4,
  0.1,
  0.2,
  0.3,
  0.2,
  0.1,
];

function generarSimulacionTermostato(): readonly VistaTermostatoSim[] {
  const pasos: VistaTermostatoSim[] = [];
  const historial: MuestraTermostato[] = [];
  let temp = TEMPERATURA_INICIAL;

  for (let i = 0; i < PERTURBACIONES.length; i++) {
    const temperaturaActual = Math.round(temp * 100) / 100;
    const enfriar = debeEnfriar(temperaturaActual, THERMOSTAT_LIMITS, THERMOSTAT_TARGET);
    historial.push({ temperatura: temperaturaActual, enfriando: enfriar });

    const esUltimo = i === PERTURBACIONES.length - 1;
    pasos.push({
      paso: i + 1,
      temperatura: temperaturaActual,
      objetivo: THERMOSTAT_TARGET,
      limites: THERMOSTAT_LIMITS,
      enfriando: enfriar,
      historial: [...historial],
      estado: esUltimo
        ? "SUCCEEDED · REQUIRED_STEPS_COMPLETED · Run 386"
        : "En curso",
      zona: clasificarZona(temperaturaActual, THERMOSTAT_LIMITS),
    });

    const efectoControl = enfriar ? -1.1 : 0.75;
    temp = temperaturaActual + efectoControl + PERTURBACIONES[i];
  }

  return pasos;
}

export const THERMOSTAT_STEPS: readonly VistaTermostatoSim[] =
  generarSimulacionTermostato();
