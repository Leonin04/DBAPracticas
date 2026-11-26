import React from "react";
import { Easing, interpolate, useCurrentFrame } from "remotion";
import { AgentCycleStrip } from "../components/AgentCycleHud";
import { ArcadeShell, HudBadge } from "../components/ArcadeShell";
import {
  GRID_LEVEL_1,
  GRID_LEVEL_2,
  LEVEL_C_MAZE,
  LEVEL_U_BARRIER,
  type Posicion,
  type VistaGridSim,
} from "../sim/gridSim";
import { COLORS, FONT_MONO, NEU } from "../theme";

// 1740 frames = 58 s
// 0..700: Nivel 1 (32 f por paso)
// 700..820: Transición auto-avance 8 s
// 820..1740: Nivel 2 (17 f por paso)
export const Scene08GridGui: React.FC = () => {
  const frame = useCurrentFrame();

  const isLevel2 = frame >= 820;
  const isTransitionWait = frame >= 640 && frame < 820;

  let config = LEVEL_U_BARRIER;
  let vista: VistaGridSim;
  let finished = false;
  let nextEnabled = false;
  let activeCycleStep: 0 | 1 | 2 | 3 = 0;

  if (!isLevel2) {
    config = LEVEL_U_BARRIER;
    const raw = Math.max(0, frame - 36);
    const idx = Math.min(GRID_LEVEL_1.length - 1, Math.floor(raw / 32));
    vista = GRID_LEVEL_1[idx];
    finished = idx === GRID_LEVEL_1.length - 1 && frame >= 36 + (GRID_LEVEL_1.length - 1) * 32;
    nextEnabled = finished;
    activeCycleStep = finished ? 0 : (Math.min(3, Math.floor((raw % 32) / 8)) as 0 | 1 | 2 | 3);
  } else {
    config = LEVEL_C_MAZE;
    const raw = Math.max(0, frame - 850);
    const idx = Math.min(GRID_LEVEL_2.length - 1, Math.floor(raw / 17));
    vista = GRID_LEVEL_2[idx];
    finished =
      idx === GRID_LEVEL_2.length - 1 &&
      frame >= 850 + (GRID_LEVEL_2.length - 1) * 17;
    nextEnabled = false;
    activeCycleStep = finished ? 0 : (Math.min(3, Math.floor((raw % 17) / 4.25)) as 0 | 1 | 2 | 3);
  }

  const clearOpacity = interpolate(frame, [1610, 1638], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const clearScale = interpolate(frame, [1610, 1640], [0.88, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

  const modoColor = colorDeModo(vista.modo);
  const modoCorto = vista.modo.startsWith("Rodeo")
    ? "BUG0"
    : vista.modo.startsWith("Exploración")
      ? "BFS-F"
      : vista.modo.startsWith("Ruta")
        ? "BFS-M"
        : "DIRECTO";

  return (
    <ArcadeShell
      stageTag="STAGE 02 · GUI"
      stageTitle="VISORGRID.JAVA"
      accentColor={COLORS.verde}
    >
      {/* Barra en vivo del ciclo del agente */}
      <AgentCycleStrip
        compact
        activeStep={activeCycleStep}
        values={[
          finished ? "SUCCEEDED" : "ACTIVE",
          `(${vista.posicion.x},${vista.posicion.y}) ⚡${vista.energia}`,
          modoCorto,
          vista.siguiente ?? "META ✓",
        ]}
      />

      {/* Ventana fiel de VisorGrid con marco neumórfico */}
      <div
        style={{
          ...NEU.raised(),
          flex: 1,
          minHeight: 0,
          backgroundColor: COLORS.fondo,
          borderRadius: 22,
          overflow: "hidden",
          display: "flex",
          flexDirection: "column",
        }}
      >
        {/* Barra de título */}
        <div
          style={{
            backgroundColor: "#0B1120",
            padding: "10px 22px",
            borderBottom: `1px solid ${COLORS.borde}`,
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
          }}
        >
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <span style={dotStyle("#EF4444")} />
            <span style={dotStyle("#F59E0B")} />
            <span style={dotStyle("#10B981")} />
            <span
              style={{
                marginLeft: 12,
                fontFamily: FONT_MONO,
                fontSize: 19,
                fontWeight: 700,
                color: COLORS.texto,
              }}
            >
              DBA Lab · Grid
            </span>
          </div>

          <div style={{ display: "flex", gap: 12 }}>
            <HudBadge label={config.nombre} color={COLORS.cian} />
            {isTransitionWait && (
              <HudBadge label="AUTO-AVANCE 8 s" color={COLORS.ambar} />
            )}
            {isLevel2 && finished && (
              <HudBadge label="AUTO-CIERRE 15 s" color={COLORS.ambar} />
            )}
          </div>
        </div>

        {/* Cuerpo del visor */}
        <div
          style={{
            flex: 1,
            minHeight: 0,
            padding: "14px 26px",
            display: "flex",
            flexDirection: "column",
            gap: 10,
            position: "relative",
          }}
        >
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
            }}
          >
            <div style={{ fontSize: 23, fontWeight: 700, color: COLORS.texto }}>
              Reto {config.challengeIndex} de {config.totalChallenges} · challengeId{" "}
              {config.challengeId}
            </div>
            <div
              style={{
                fontFamily: FONT_MONO,
                fontSize: 17,
                padding: "6px 16px",
                borderRadius: 8,
                backgroundColor: nextEnabled ? COLORS.cian : COLORS.panel,
                color: nextEnabled ? COLORS.fondoOscuro : COLORS.textoSuave,
                fontWeight: 700,
                border: `1px solid ${nextEnabled ? COLORS.cian : COLORS.borde}`,
                opacity: nextEnabled ? 1 : 0.55,
              }}
            >
              Siguiente reto (S)
            </div>
          </div>

          <div
            style={{
              fontFamily: FONT_MONO,
              fontSize: 21,
              color: COLORS.texto,
              backgroundColor: "rgba(30, 41, 59, 0.6)",
              padding: "9px 18px",
              borderRadius: 10,
              border: `1px solid ${COLORS.borde}`,
              display: "flex",
              justifyContent: "space-between",
            }}
          >
            <span>
              Modo: <strong style={{ color: modoColor }}>{vista.modo}</strong>
            </span>
            <span>
              Siguiente:{" "}
              <strong style={{ color: COLORS.cian }}>
                {vista.siguiente ?? "—"}
              </strong>
              {"   ·   "}Pasos: <strong>{vista.movimientos}</strong>
              {"   ·   "}Energía:{" "}
              <strong
                style={{
                  color: vista.energia <= 6 ? COLORS.ambar : COLORS.verde,
                }}
              >
                {vista.energia}
              </strong>
            </span>
          </div>

          {/* Tablero 12x12 + Indicador compacto de modo */}
          <div
            style={{
              flex: 1,
              minHeight: 0,
              display: "grid",
              gridTemplateColumns: "1fr 330px",
              gap: 22,
              alignItems: "center",
            }}
          >
            <GridBoard vista={vista} />

            <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
              <ModeChip label="Avance directo" active={vista.modo === "Avance directo"} color={COLORS.cian} />
              <ModeChip label="Rodeo · Bug0" active={vista.modo.startsWith("Rodeo")} color={COLORS.ambar} />
              <ModeChip label="Exploración · BFS" active={vista.modo === "Exploración · BFS"} color={COLORS.purpura} />
              <ModeChip label="Ruta conocida · BFS" active={vista.modo === "Ruta conocida · BFS"} color={COLORS.verde} />
            </div>
          </div>

          {/* Pie */}
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              fontFamily: FONT_MONO,
              fontSize: 18,
            }}
          >
            <div style={{ color: COLORS.textoSuave }}>
              A Agente · M Meta · Azul Visitada · Gris Libre · Marrón Bloqueada
            </div>
            <div
              style={{
                fontWeight: 700,
                color: finished ? COLORS.verde : COLORS.cian,
              }}
            >
              {vista.estado}
            </div>
          </div>

          {isLevel2 && finished && (
            <div
              style={{
                position: "absolute",
                right: 36,
                bottom: 58,
                backgroundColor: "rgba(15, 23, 42, 0.95)",
                border: `3px solid ${COLORS.verde}`,
                borderRadius: 16,
                padding: "14px 26px",
                boxShadow: "0 0 36px rgba(163, 230, 110, 0.35)",
                opacity: clearOpacity,
                scale: `${clearScale}`,
              }}
            >
              <div
                style={{
                  fontFamily: FONT_MONO,
                  fontSize: 30,
                  fontWeight: 700,
                  color: COLORS.verde,
                }}
              >
                ★ STAGE 02 CLEAR!
              </div>
            </div>
          )}
        </div>
      </div>
    </ArcadeShell>
  );
};

const GridBoard: React.FC<{ readonly vista: VistaGridSim }> = ({ vista }) => {
  const libres = new Set(vista.libres.map((p) => `${p.x},${p.y}`));
  const bloqueadas = new Set(vista.bloqueadas.map((p) => `${p.x},${p.y}`));
  const visitadas = new Set(vista.visitadas.map((p) => `${p.x},${p.y}`));

  const cells: Posicion[] = [];
  for (let y = -1; y <= 10; y++) {
    for (let x = -1; x <= 10; x++) {
      cells.push({ x, y });
    }
  }

  return (
    <div
      style={{
        display: "grid",
        gridTemplateColumns: "repeat(12, 43px)",
        gap: 4,
        justifyContent: "center",
        padding: 12,
        backgroundColor: "#0B1120",
        borderRadius: 14,
        border: `1px solid ${COLORS.borde}`,
      }}
    >
      {cells.map((c) => {
        const k = `${c.x},${c.y}`;
        const isAgente = c.x === vista.posicion.x && c.y === vista.posicion.y;
        const isMeta = c.x === vista.objetivo.x && c.y === vista.objetivo.y;
        const isOut = c.x < 0 || c.y < 0 || c.x > 9 || c.y > 9;

        let color: string = isOut ? "rgba(30, 41, 59, 0.35)" : COLORS.panel;
        if (bloqueadas.has(k)) {
          color = COLORS.limiteMuro;
        } else if (visitadas.has(k)) {
          color = COLORS.margenVisitada;
        } else if (libres.has(k)) {
          color = COLORS.escalaLibre;
        }

        if (isMeta) color = COLORS.verde;
        if (isAgente) color = COLORS.cian;

        let marca = "";
        if (isAgente && isMeta) marca = "✓";
        else if (isAgente) marca = "A";
        else if (isMeta) marca = "M";

        return (
          <div
            key={k}
            style={{
              width: 43,
              height: 43,
              borderRadius: 6,
              backgroundColor: color,
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              fontFamily: FONT_MONO,
              fontSize: 21,
              fontWeight: 700,
              color: COLORS.fondo,
            }}
          >
            {marca}
          </div>
        );
      })}
    </div>
  );
};

const ModeChip: React.FC<{
  readonly label: string;
  readonly active: boolean;
  readonly color: string;
}> = ({ label, active, color }) => (
  <div
    style={{
      ...(active ? NEU.raisedActive(color) : NEU.inset()),
      borderLeft: `7px solid ${color}`,
      borderRadius: 14,
      padding: "18px 20px",
      opacity: active ? 1 : 0.55,
      scale: active ? "1.04" : "1",
      fontFamily: FONT_MONO,
      fontSize: 22,
      fontWeight: 700,
      color: active ? color : COLORS.textoSuave,
    }}
  >
    {active ? "▶ " : ""}
    {label}
  </div>
);

function colorDeModo(modo: string): string {
  if (modo.startsWith("Ruta")) return COLORS.verde;
  if (modo.startsWith("Exploración")) return COLORS.purpura;
  if (modo.startsWith("Rodeo")) return COLORS.ambar;
  return COLORS.cian;
}

function dotStyle(color: string): React.CSSProperties {
  return {
    width: 13,
    height: 13,
    borderRadius: "50%",
    backgroundColor: color,
    display: "inline-block",
  };
}
