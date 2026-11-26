export type DireccionGrid = "NORTE" | "ESTE" | "SUR" | "OESTE";

export interface Posicion {
  readonly x: number;
  readonly y: number;
}

export interface ObstaculosAdyacentes {
  readonly north: boolean;
  readonly east: boolean;
  readonly south: boolean;
  readonly west: boolean;
}

export interface VistaGridSim {
  readonly paso: number;
  readonly posicion: Posicion;
  readonly objetivo: Posicion;
  readonly libres: readonly Posicion[];
  readonly bloqueadas: readonly Posicion[];
  readonly visitadas: readonly Posicion[];
  readonly movimientos: number;
  readonly energia: number;
  readonly siguiente: DireccionGrid | null;
  readonly modo: string;
  readonly estado: string;
}

const DIRECCIONES: readonly DireccionGrid[] = ["NORTE", "ESTE", "SUR", "OESTE"];

const DELTAS: Record<DireccionGrid, { readonly dx: number; readonly dy: number }> = {
  NORTE: { dx: 0, dy: -1 },
  ESTE: { dx: 1, dy: 0 },
  SUR: { dx: 0, dy: 1 },
  OESTE: { dx: -1, dy: 0 },
};

function keyPos(p: Posicion): string {
  return `${p.x},${p.y}`;
}

function parsePos(k: string): Posicion {
  const [xStr, yStr] = k.split(",");
  return { x: Number(xStr), y: Number(yStr) };
}

function moverDesde(p: Posicion, dir: DireccionGrid): Posicion {
  const d = DELTAS[dir];
  return { x: p.x + d.dx, y: p.y + d.dy };
}

function izquierda(dir: DireccionGrid): DireccionGrid {
  const idx = DIRECCIONES.indexOf(dir);
  return DIRECCIONES[(idx + 3) % 4];
}

function derecha(dir: DireccionGrid): DireccionGrid {
  const idx = DIRECCIONES.indexOf(dir);
  return DIRECCIONES[(idx + 1) % 4];
}

function opuesta(dir: DireccionGrid): DireccionGrid {
  const idx = DIRECCIONES.indexOf(dir);
  return DIRECCIONES[(idx + 2) % 4];
}

function bloquea(adj: ObstaculosAdyacentes, dir: DireccionGrid): boolean {
  switch (dir) {
    case "NORTE":
      return adj.north;
    case "ESTE":
      return adj.east;
    case "SUR":
      return adj.south;
    case "OESTE":
      return adj.west;
  }
}

function manhattan(a: Posicion, b: Posicion): number {
  return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
}

class MapaGrid {
  private readonly visitas = new Map<string, number>();
  private readonly libres = new Set<string>();
  private readonly obstaculos = new Set<string>();

  registrarPaso(actual: Posicion, adj: ObstaculosAdyacentes): void {
    const kActual = keyPos(actual);
    this.visitas.set(kActual, (this.visitas.get(kActual) ?? 0) + 1);
    this.libres.add(kActual);

    for (const dir of DIRECCIONES) {
      const vecina = moverDesde(actual, dir);
      const kVecina = keyPos(vecina);
      if (bloquea(adj, dir)) {
        this.obstaculos.add(kVecina);
      } else {
        this.libres.add(kVecina);
      }
    }
  }

  getVisitas(pos: Posicion): number {
    return this.visitas.get(keyPos(pos)) ?? 0;
  }

  esObstaculo(pos: Posicion): boolean {
    return this.obstaculos.has(keyPos(pos));
  }

  esLibre(pos: Posicion): boolean {
    return this.libres.has(keyPos(pos));
  }

  esFrontera(pos: Posicion): boolean {
    if (!this.esLibre(pos)) {
      return false;
    }
    for (const dir of DIRECCIONES) {
      const vecina = moverDesde(pos, dir);
      if (!this.esLibre(vecina) && !this.esObstaculo(vecina)) {
        return true;
      }
    }
    return false;
  }

  snapshotLibres(): Posicion[] {
    return Array.from(this.libres).map(parsePos);
  }

  snapshotObstaculos(): Posicion[] {
    return Array.from(this.obstaculos).map(parsePos);
  }

  snapshotVisitadas(): Posicion[] {
    return Array.from(this.visitas.keys()).map(parsePos);
  }
}

interface RutaGrid {
  readonly pasos: number;
  readonly primerPaso: DireccionGrid | null;
}

function calcularRutasBFS(origen: Posicion, mapa: MapaGrid): Map<string, RutaGrid> {
  const rutas = new Map<string, RutaGrid>();
  const pendientes: Posicion[] = [];
  rutas.set(keyPos(origen), { pasos: 0, primerPaso: null });
  pendientes.push(origen);

  while (pendientes.length > 0) {
    const actual = pendientes.shift()!;
    const ruta = rutas.get(keyPos(actual))!;
    for (const dir of DIRECCIONES) {
      const vecina = moverDesde(actual, dir);
      const kVecina = keyPos(vecina);
      if (mapa.esLibre(vecina) && !rutas.has(kVecina)) {
        const primerPaso = ruta.pasos === 0 ? dir : ruta.primerPaso;
        rutas.set(kVecina, { pasos: ruta.pasos + 1, primerPaso });
        pendientes.push(vecina);
      }
    }
  }

  return rutas;
}

class EstrategiaHibridaGrid {
  private readonly bloqueos = new Set<string>();
  private readonly estadosRodeo = new Set<string>();
  private frontera: Posicion | null = null;
  private rumbo: DireccionGrid | null = null;
  private manoIzquierda = false;
  private distanciaContacto = 0;
  private pasosRodeo = 0;
  private modo = "Avance directo";

  modoActual(): string {
    return this.modo;
  }

  decidirMovimiento(
    actual: Posicion,
    objetivo: Posicion,
    adyacentes: ObstaculosAdyacentes,
    mapa: MapaGrid,
    energiaRestante: number
  ): DireccionGrid | null {
    let resultado: DireccionGrid | null = null;
    this.modo = "Sin movimiento viable";
    const distancia = manhattan(actual, objetivo);

    if (distancia > 0 && distancia <= energiaRestante) {
      const rutas = calcularRutasBFS(actual, mapa);
      const rutaMeta = rutas.get(keyPos(objetivo));

      if (rutaMeta && rutaMeta.pasos <= energiaRestante && rutaMeta.primerPaso) {
        this.modo = "Ruta conocida · BFS";
        resultado = rutaMeta.primerPaso;
      } else {
        let decidido = false;

        if (this.frontera !== null) {
          const rutaFrontera = rutas.get(keyPos(this.frontera));
          if (
            mapa.esFrontera(this.frontera) &&
            this.tengoEnergiaSuficienteRuta(
              rutaFrontera,
              this.frontera,
              objetivo,
              energiaRestante
            )
          ) {
            this.modo = "Exploración · BFS";
            resultado = rutaFrontera!.primerPaso;
            decidido = true;
          } else if (
            keyPos(this.frontera) !== keyPos(actual) ||
            this.buscarAvanceDirecto(actual, objetivo, adyacentes, mapa) === null
          ) {
            resultado = this.buscarMejorFrontera(
              objetivo,
              mapa,
              rutas,
              energiaRestante
            );
            decidido = true;
          } else {
            this.frontera = null;
          }
        }

        if (!decidido) {
          resultado = this.decidirAvanceORodeo(
            actual,
            objetivo,
            adyacentes,
            mapa,
            energiaRestante,
            distancia
          );
          if (resultado === null) {
            resultado = this.buscarMejorFrontera(
              objetivo,
              mapa,
              rutas,
              energiaRestante
            );
          }
        }
      }
    }

    return resultado;
  }

  private decidirAvanceORodeo(
    actual: Posicion,
    objetivo: Posicion,
    adyacentes: ObstaculosAdyacentes,
    mapa: MapaGrid,
    energiaRestante: number,
    distancia: number
  ): DireccionGrid | null {
    let resultado: DireccionGrid | null = null;
    const avance = this.buscarAvanceDirecto(actual, objetivo, adyacentes, mapa);

    if (this.rumbo === null) {
      if (avance !== null) {
        this.modo = "Avance directo";
        resultado = avance;
      } else {
        const salida = this.iniciarRodeo(actual, objetivo, adyacentes, mapa);
        if (
          salida !== null &&
          this.tengoEnergiaSuficientePaso(salida, actual, objetivo, energiaRestante)
        ) {
          this.modo = this.descripcionRodeo();
          resultado = salida;
        }
      }
    } else {
      const lateral = this.manoIzquierda
        ? izquierda(this.rumbo)
        : derecha(this.rumbo);
      if (
        this.pasosRodeo >= 2 &&
        !bloquea(adyacentes, lateral) &&
        distancia < this.distanciaContacto &&
        avance !== null
      ) {
        this.rumbo = null;
        this.modo = "Avance directo";
        resultado = avance;
      } else {
        const kEstado = `${actual.x},${actual.y},${this.rumbo}`;
        if (!this.estadosRodeo.has(kEstado)) {
          this.estadosRodeo.add(kEstado);
          const orden: readonly DireccionGrid[] = [
            lateral,
            this.rumbo,
            opuesta(lateral),
            opuesta(this.rumbo),
          ];
          let primeraLibreEvaluada = false;
          let i = 0;

          while (i < orden.length && !primeraLibreEvaluada) {
            const direccion = orden[i];
            if (!bloquea(adyacentes, direccion)) {
              primeraLibreEvaluada = true;
              if (
                this.tengoEnergiaSuficientePaso(
                  direccion,
                  actual,
                  objetivo,
                  energiaRestante
                )
              ) {
                this.rumbo = direccion;
                this.pasosRodeo++;
                this.modo = this.descripcionRodeo();
                resultado = direccion;
              }
            }
            i++;
          }
        }
      }
    }

    return resultado;
  }

  private iniciarRodeo(
    actual: Posicion,
    objetivo: Posicion,
    adyacentes: ObstaculosAdyacentes,
    mapa: MapaGrid
  ): DireccionGrid | null {
    let resultado: DireccionGrid | null = null;
    let intencion: DireccionGrid | null = null;
    this.distanciaContacto = manhattan(actual, objetivo);
    let i = 0;

    while (i < DIRECCIONES.length && intencion === null) {
      if (manhattan(moverDesde(actual, DIRECCIONES[i]), objetivo) < this.distanciaContacto) {
        intencion = DIRECCIONES[i];
      }
      i++;
    }

    if (intencion !== null) {
      const kContacto = `${actual.x},${actual.y},${intencion}`;
      if (!this.bloqueos.has(kContacto)) {
        this.bloqueos.add(kContacto);
        const dirIzq = izquierda(intencion);
        const dirDer = derecha(intencion);
        let rumboElegido = true;

        if (
          this.prefiereGiroIzquierdo(
            actual,
            objetivo,
            adyacentes,
            mapa,
            dirIzq,
            dirDer
          )
        ) {
          this.rumbo = dirIzq;
          this.manoIzquierda = false;
        } else if (!bloquea(adyacentes, dirDer)) {
          this.rumbo = dirDer;
          this.manoIzquierda = true;
        } else if (!bloquea(adyacentes, opuesta(intencion))) {
          this.rumbo = opuesta(intencion);
          this.manoIzquierda = true;
        } else {
          rumboElegido = false;
        }

        if (rumboElegido && this.rumbo !== null) {
          this.estadosRodeo.clear();
          this.pasosRodeo = 1;
          resultado = this.rumbo;
        }
      }
    }

    return resultado;
  }

  private buscarMejorFrontera(
    objetivo: Posicion,
    mapa: MapaGrid,
    rutas: Map<string, RutaGrid>,
    energia: number
  ): DireccionGrid | null {
    let resultado: DireccionGrid | null = null;
    this.rumbo = null;
    this.frontera = null;
    let mejorRuta: RutaGrid | null = null;
    let mejorCoste = Number.MAX_SAFE_INTEGER;

    for (const [kCand, ruta] of rutas.entries()) {
      const candidata = parsePos(kCand);
      if (
        mapa.esFrontera(candidata) &&
        this.tengoEnergiaSuficienteRuta(ruta, candidata, objetivo, energia)
      ) {
        const coste = ruta.pasos + manhattan(candidata, objetivo);
        if (
          coste < mejorCoste ||
          (coste === mejorCoste && mejorRuta !== null && ruta.pasos < mejorRuta.pasos)
        ) {
          this.frontera = candidata;
          mejorRuta = ruta;
          mejorCoste = coste;
        }
      }
    }

    if (mejorRuta !== null && mejorRuta.primerPaso !== null) {
      this.modo = "Exploración · BFS";
      resultado = mejorRuta.primerPaso;
    }

    return resultado;
  }

  private descripcionRodeo(): string {
    return this.manoIzquierda
      ? "Rodeo · mano izquierda"
      : "Rodeo · mano derecha";
  }

  private prefiereGiroIzquierdo(
    actual: Posicion,
    objetivo: Posicion,
    adyacentes: ObstaculosAdyacentes,
    mapa: MapaGrid,
    dirIzq: DireccionGrid,
    dirDer: DireccionGrid
  ): boolean {
    if (bloquea(adyacentes, dirIzq)) {
      return false;
    }
    if (bloquea(adyacentes, dirDer)) {
      return true;
    }
    const posIzq = moverDesde(actual, dirIzq);
    const posDer = moverDesde(actual, dirDer);
    const izqNueva = mapa.getVisitas(posIzq) === 0;
    const derNueva = mapa.getVisitas(posDer) === 0;
    if (izqNueva && !derNueva) {
      return true;
    }
    return (
      izqNueva === derNueva &&
      manhattan(posIzq, objetivo) < manhattan(posDer, objetivo)
    );
  }

  private buscarAvanceDirecto(
    actual: Posicion,
    objetivo: Posicion,
    adyacentes: ObstaculosAdyacentes,
    mapa: MapaGrid
  ): DireccionGrid | null {
    const distanciaActual = manhattan(actual, objetivo);
    for (const dir of DIRECCIONES) {
      const vecina = moverDesde(actual, dir);
      if (
        !bloquea(adyacentes, dir) &&
        mapa.getVisitas(vecina) === 0 &&
        manhattan(vecina, objetivo) < distanciaActual
      ) {
        return dir;
      }
    }
    return null;
  }

  private tengoEnergiaSuficienteRuta(
    ruta: RutaGrid | undefined,
    destino: Posicion,
    objetivo: Posicion,
    energia: number
  ): boolean {
    return (
      ruta !== undefined &&
      ruta.pasos > 0 &&
      ruta.pasos + manhattan(destino, objetivo) <= energia
    );
  }

  private tengoEnergiaSuficientePaso(
    dir: DireccionGrid,
    actual: Posicion,
    objetivo: Posicion,
    energia: number
  ): boolean {
    return 1 + manhattan(moverDesde(actual, dir), objetivo) <= energia;
  }
}

export interface GridLevelConfig {
  readonly challengeId: number;
  readonly challengeIndex: number;
  readonly totalChallenges: number;
  readonly nombre: string;
  readonly width: number;
  readonly height: number;
  readonly inicio: Posicion;
  readonly objetivo: Posicion;
  readonly energiaInicial: number;
  readonly muros: readonly Posicion[];
}

function leerBumpers(pos: Posicion, config: GridLevelConfig, setMuros: Set<string>): ObstaculosAdyacentes {
  const estaBloqueada = (p: Posicion): boolean =>
    p.x < 0 ||
    p.y < 0 ||
    p.x >= config.width ||
    p.y >= config.height ||
    setMuros.has(keyPos(p));

  return {
    north: estaBloqueada(moverDesde(pos, "NORTE")),
    east: estaBloqueada(moverDesde(pos, "ESTE")),
    south: estaBloqueada(moverDesde(pos, "SUR")),
    west: estaBloqueada(moverDesde(pos, "OESTE")),
  };
}

export function simularNivelGrid(config: GridLevelConfig): readonly VistaGridSim[] {
  const setMuros = new Set(config.muros.map(keyPos));
  const mapa = new MapaGrid();
  const estrategia = new EstrategiaHibridaGrid();
  const vistas: VistaGridSim[] = [];

  let actual = config.inicio;
  let energia = config.energiaInicial;
  let movimientos = 0;

  for (let turno = 0; turno < 200; turno++) {
    const bumpers = leerBumpers(actual, config, setMuros);
    mapa.registrarPaso(actual, bumpers);

    if (actual.x === config.objetivo.x && actual.y === config.objetivo.y) {
      vistas.push({
        paso: turno + 1,
        posicion: actual,
        objetivo: config.objetivo,
        libres: mapa.snapshotLibres(),
        bloqueadas: mapa.snapshotObstaculos(),
        visitadas: mapa.snapshotVisitadas(),
        movimientos,
        energia,
        siguiente: null,
        modo: estrategia.modoActual(),
        estado: `SUCCEEDED · GOAL_REACHED · Run ${config.challengeId * 100 + 12}`,
      });
      break;
    }

    const decision = estrategia.decidirMovimiento(
      actual,
      config.objetivo,
      bumpers,
      mapa,
      energia
    );

    vistas.push({
      paso: turno + 1,
      posicion: actual,
      objetivo: config.objetivo,
      libres: mapa.snapshotLibres(),
      bloqueadas: mapa.snapshotObstaculos(),
      visitadas: mapa.snapshotVisitadas(),
      movimientos,
      energia,
      siguiente: decision,
      modo: estrategia.modoActual(),
      estado: "En curso",
    });

    if (decision === null) {
      vistas.push({
        paso: turno + 2,
        posicion: actual,
        objetivo: config.objetivo,
        libres: mapa.snapshotLibres(),
        bloqueadas: mapa.snapshotObstaculos(),
        visitadas: mapa.snapshotVisitadas(),
        movimientos,
        energia,
        siguiente: null,
        modo: "Sin movimiento viable",
        estado: "INTERRUPTED · STUDENT_ABANDONED",
      });
      break;
    }

    actual = moverDesde(actual, decision);
    movimientos++;
    energia--;
  }

  return vistas;
}

// Nivel 1: Barrera en U · 10x10 (fiel a Pr2.pdf p. 4)
export const LEVEL_U_BARRIER: GridLevelConfig = {
  challengeId: 5,
  challengeIndex: 1,
  totalChallenges: 2,
  nombre: "Barrera en U · 10×10",
  width: 10,
  height: 10,
  inicio: { x: 5, y: 2 },
  objetivo: { x: 5, y: 9 },
  energiaInicial: 28,
  muros: [
    { x: 4, y: 4 },
    { x: 4, y: 5 },
    { x: 4, y: 6 },
    { x: 4, y: 7 },
    { x: 5, y: 7 },
    { x: 6, y: 7 },
    { x: 7, y: 7 },
    { x: 7, y: 6 },
    { x: 7, y: 5 },
  ],
};

// Nivel 2: Isla + Barrera en C · 10x10 (basado en Pr2.pdf p. 5)
// Activa todos los modos reales: Avance directo, Rodeo (izq y der), Exploración · BFS y Ruta conocida · BFS
export const LEVEL_C_MAZE: GridLevelConfig = {
  challengeId: 7,
  challengeIndex: 2,
  totalChallenges: 2,
  nombre: "Barrera en C · 10×10",
  width: 10,
  height: 10,
  inicio: { x: 2, y: 5 },
  objetivo: { x: 7, y: 5 },
  energiaInicial: 48,
  muros: [
    // Bolsillo e isla izquierda que provoca detección de bucle y salto a Exploración · BFS
    { x: 3, y: 4 },
    { x: 4, y: 4 },
    { x: 4, y: 5 },
    { x: 4, y: 6 },
    { x: 3, y: 6 },
    { x: 2, y: 4 },
    { x: 2, y: 6 },
    // Barrera en C abierta por la derecha (inspirada en Pr2.pdf p. 5)
    { x: 6, y: 2 },
    { x: 7, y: 2 },
    { x: 8, y: 2 },
    { x: 6, y: 3 },
    { x: 8, y: 3 },
    { x: 6, y: 4 },
    { x: 6, y: 5 },
    { x: 6, y: 6 },
    { x: 6, y: 7 },
    { x: 7, y: 7 },
    { x: 8, y: 7 },
  ],
};

export const GRID_LEVEL_1: readonly VistaGridSim[] = simularNivelGrid(LEVEL_U_BARRIER);
export const GRID_LEVEL_2: readonly VistaGridSim[] = simularNivelGrid(LEVEL_C_MAZE);
