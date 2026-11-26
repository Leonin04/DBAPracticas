import React from "react";
import { Easing, interpolate, useCurrentFrame } from "remotion";
import { AgentCycleStrip } from "../components/AgentCycleHud";
import { ArcadeShell, HudBadge } from "../components/ArcadeShell";
import {
  THERMOSTAT_LIMITS,
  THERMOSTAT_MARGIN,
  THERMOSTAT_STEPS,
} from "../sim/thermostatSim";
import { COLORS, FONT_MONO, NEU } from "../theme";

// 1080 frames = 36 s
// 0..84: Iniciando visor
// 84..852: 16 pasos (48 frames por paso -> 4 fases del ciclo de 12 frames cada una)
// 852..1080: SUCCEEDED + STAGE 01 CLEAR + AUTO-CIERRE 15 s
export const Scene05ThermostatGui: React.FC = () => {
  const frame = useCurrentFrame();

  const stepIndex = Math.min(
    THERMOSTAT_STEPS.length - 1,
    Math.max(0, Math.floor((frame - 84) / 48))
  );
  const inStepFrame = frame >= 84 ? (frame - 84) % 48 : 0;
  const started = frame >= 60;
  const vista = THERMOSTAT_STEPS[stepIndex];
  const finished = frame >= 852;

  const activeCycleStep: 0 | 1 | 2 | 3 = finished
    ? 0
    : !started
      ? 0
      : (Math.min(3, Math.floor(inStepFrame / 12)) as 0 | 1 | 2 | 3);

  const windowScale = interpolate(frame, [0, 20], [0.96, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

  const clearOpacity = interpolate(frame, [880, 905], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const clearScale = interpolate(frame, [880, 908], [0.85, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

  const actualTemp = started ? vista.temperatura : null;
  const enfriando = started ? vista.enfriando : null;
  const historial = started ? vista.historial : [];
  const pasos = started ? vista.paso : 0;
  const estado = !started
    ? "Iniciando"
    : finished
      ? "SUCCEEDED · REQUIRED_STEPS_COMPLETED · Run 386"
      : "En curso";

  const lower = THERMOSTAT_LIMITS.lower;
  const upper = THERMOSTAT_LIMITS.upper;
  const amplitud = upper - lower;
  const minEscala = lower - amplitud * 0.15;
  const maxEscala = upper + amplitud * 0.15;

  const tempToPct = (val: number) => {
    const p = (val - minEscala) / (maxEscala - minEscala);
    return (1 - Math.max(0, Math.min(1, p))) * 100;
  };

  const yUpper = tempToPct(upper);
  const yLower = tempToPct(lower);
  const yMargenSup = tempToPct(upper - THERMOSTAT_MARGIN);
  const yMargenInf = tempToPct(lower + THERMOSTAT_MARGIN);
  const yTarget = tempToPct(vista.objetivo);

  return (
    <ArcadeShell
      stageTag="STAGE 01 · GUI"
      stageTitle="VISORTERMOSTATO.JAVA"
      accentColor={COLORS.cian}
    >
      {/* Barra en vivo del ciclo del agente */}
      <AgentCycleStrip
        compact
        activeStep={activeCycleStep}
        values={[
          finished ? "SUCCEEDED" : "ACTIVE",
          actualTemp !== null ? `${actualTemp.toFixed(1)}°C` : "...",
          enfriando === null ? "..." : enfriando ? "ON" : "OFF",
          finished ? "FIN" : `PASO ${pasos}`,
        ]}
      />

      {/* Ventana fiel de VisorTermostato con marco neumórfico */}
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
          scale: `${windowScale}`,
        }}
      >
        {/* Barra de título SO */}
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
              DBA Lab · Termostato
            </span>
          </div>
          {finished && (
            <HudBadge label="AUTO-CIERRE 15 s" color={COLORS.ambar} />
          )}
        </div>

        {/* Contenido interior */}
        <div
          style={{
            flex: 1,
            minHeight: 0,
            padding: "14px 24px",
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
            <div style={{ fontSize: 24, fontWeight: 700, color: COLORS.texto }}>
              Reto 1 · 1 de 1
            </div>
            <div
              style={{
                fontFamily: FONT_MONO,
                fontSize: 17,
                padding: "6px 16px",
                borderRadius: 8,
                backgroundColor: COLORS.panel,
                color: COLORS.textoSuave,
                border: `1px solid ${COLORS.borde}`,
                opacity: 0.55,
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
              backgroundColor: "rgba(30, 41, 59, 0.55)",
              padding: "9px 18px",
              borderRadius: 10,
              border: `1px solid ${COLORS.borde}`,
            }}
          >
            Actual:{" "}
            <strong style={{ color: COLORS.cian }}>
              {actualTemp !== null ? `${actualTemp.toFixed(2)} °C` : "—"}
            </strong>
            {"   ·   "}Objetivo:{" "}
            <strong style={{ color: COLORS.verde }}>20.00 °C</strong>
            {"   ·   "}Límites: <strong>[15.0, 25.0] °C</strong>
            {"   ·   "}Refrigeración:{" "}
            <strong
              style={{
                color:
                  enfriando === null
                    ? COLORS.textoSuave
                    : enfriando
                      ? COLORS.cian
                      : COLORS.texto,
              }}
            >
              {enfriando === null ? "—" : enfriando ? "Encendida" : "Apagada"}
            </strong>
            {"   ·   "}Pasos: <strong>{pasos}</strong>
          </div>

          {/* Paneles centrales */}
          <div
            style={{
              flex: 1,
              minHeight: 0,
              display: "grid",
              gridTemplateColumns: "270px 1fr",
              gap: 18,
            }}
          >
            {/* Cámara */}
            <div
              style={{
                backgroundColor: COLORS.panel,
                borderRadius: 16,
                padding: "12px 18px",
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                justifyContent: "space-between",
                minHeight: 0,
              }}
            >
              <div style={{ fontSize: 21, fontWeight: 700, color: COLORS.texto }}>
                Cámara
              </div>

              <div
                style={{
                  position: "relative",
                  width: 54,
                  height: 265,
                  borderRadius: 16,
                  overflow: "hidden",
                  border: `2px solid ${COLORS.fondo}`,
                  backgroundColor: COLORS.limiteMuro,
                }}
              >
                <div
                  style={{
                    position: "absolute",
                    left: 0,
                    right: 0,
                    top: `${yUpper}%`,
                    height: `${yLower - yUpper}%`,
                    backgroundColor: COLORS.margenVisitada,
                  }}
                />
                <div
                  style={{
                    position: "absolute",
                    left: 0,
                    right: 0,
                    top: `${yMargenSup}%`,
                    height: `${yMargenInf - yMargenSup}%`,
                    backgroundColor: COLORS.escalaLibre,
                  }}
                />
                <div
                  style={{
                    position: "absolute",
                    left: 0,
                    right: 0,
                    top: `${yTarget}%`,
                    height: 4,
                    backgroundColor: COLORS.verde,
                  }}
                />
                {actualTemp !== null && (
                  <div
                    style={{
                      position: "absolute",
                      left: -4,
                      right: -4,
                      top: `calc(${tempToPct(actualTemp)}% - 6px)`,
                      height: 12,
                      borderRadius: 6,
                      backgroundColor: enfriando ? COLORS.cian : COLORS.texto,
                      border: `2px solid ${COLORS.fondo}`,
                    }}
                  />
                )}
              </div>

              <div style={{ textAlign: "center" }}>
                <div
                  style={{
                    fontFamily: FONT_MONO,
                    fontSize: 24,
                    fontWeight: 700,
                    color: COLORS.texto,
                  }}
                >
                  {actualTemp !== null ? `${actualTemp.toFixed(2)} °C` : "—"}
                </div>
                <div
                  style={{
                    fontFamily: FONT_MONO,
                    fontSize: 18,
                    fontWeight: 700,
                    color:
                      enfriando === null
                        ? COLORS.textoSuave
                        : enfriando
                          ? COLORS.cian
                          : COLORS.textoSuave,
                    marginTop: 2,
                  }}
                >
                  {enfriando === null
                    ? "—"
                    : enfriando
                      ? "● ENFRIANDO"
                      : "○ APAGADO"}
                </div>
              </div>
            </div>

            {/* Evolución por paso */}
            <div
              style={{
                backgroundColor: COLORS.panel,
                borderRadius: 16,
                padding: "14px 22px",
                display: "flex",
                flexDirection: "column",
                minHeight: 0,
              }}
            >
              <div
                style={{
                  fontSize: 21,
                  fontWeight: 700,
                  color: COLORS.texto,
                  marginBottom: 8,
                }}
              >
                Evolución por paso
              </div>

              <div
                style={{
                  flex: 1,
                  minHeight: 0,
                  backgroundColor: COLORS.fondo,
                  borderRadius: 12,
                  padding: "14px 22px 18px 70px",
                  position: "relative",
                  display: "flex",
                  flexDirection: "column",
                }}
              >
                <svg
                  viewBox="0 0 1000 340"
                  preserveAspectRatio="none"
                  style={{ width: "100%", flex: 1, minHeight: 0, overflow: "visible" }}
                >
                  {[
                    { val: 25.0, label: "25.0°", color: COLORS.limiteMuro, dash: false },
                    { val: 23.0, label: "23.0°", color: COLORS.margenVisitada, dash: true },
                    { val: 20.0, label: "20.0°", color: COLORS.verde, dash: false },
                    { val: 17.0, label: "17.0°", color: COLORS.margenVisitada, dash: true },
                    { val: 15.0, label: "15.0°", color: COLORS.limiteMuro, dash: false },
                  ].map((ref) => {
                    const y = (tempToPct(ref.val) / 100) * 340;
                    return (
                      <g key={ref.label}>
                        <line
                          x1={0}
                          y1={y}
                          x2={1000}
                          y2={y}
                          stroke={ref.color}
                          strokeWidth={ref.val === 20.0 ? 3 : 2}
                          strokeDasharray={ref.dash ? "8 8" : undefined}
                        />
                        <text
                          x={-16}
                          y={y + 6}
                          textAnchor="end"
                          fill={ref.color}
                          fontSize={19}
                          fontFamily={FONT_MONO}
                          fontWeight={700}
                        >
                          {ref.label}
                        </text>
                      </g>
                    );
                  })}

                  {historial.map((m, idx) => {
                    if (idx === 0) return null;
                    const prev = historial[idx - 1];
                    const div = Math.max(15, historial.length - 1);
                    const x1 = ((idx - 1) / div) * 1000;
                    const y1 = (tempToPct(prev.temperatura) / 100) * 340;
                    const x2 = (idx / div) * 1000;
                    const y2 = (tempToPct(m.temperatura) / 100) * 340;
                    return (
                      <line
                        key={`seg-${idx}`}
                        x1={x1}
                        y1={y1}
                        x2={x2}
                        y2={y2}
                        stroke={m.enfriando ? COLORS.cian : COLORS.texto}
                        strokeWidth={4}
                        strokeLinecap="round"
                      />
                    );
                  })}

                  {historial.map((m, idx) => {
                    const div = Math.max(15, historial.length - 1);
                    const px = (idx / div) * 1000;
                    const py = (tempToPct(m.temperatura) / 100) * 340;
                    return (
                      <g key={`pt-${idx}`}>
                        <circle cx={px} cy={py} r={9} fill={COLORS.fondo} />
                        <circle
                          cx={px}
                          cy={py}
                          r={6}
                          fill={m.enfriando ? COLORS.cian : COLORS.texto}
                        />
                      </g>
                    );
                  })}
                </svg>

                {historial.length > 0 && (
                  <div
                    style={{
                      display: "flex",
                      justifyContent: "space-between",
                      fontFamily: FONT_MONO,
                      fontSize: 17,
                      color: COLORS.textoSuave,
                      marginTop: 6,
                    }}
                  >
                    <span>Paso 1</span>
                    <span>Paso {historial.length}</span>
                  </div>
                )}
              </div>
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
              Cian Enfriando · Blanco Apagado · Verde Objetivo · Azul Margen 20 % · Marrón Límites
            </div>
            <div
              style={{
                fontWeight: 700,
                color: finished ? COLORS.verde : COLORS.cian,
              }}
            >
              {estado}
            </div>
          </div>

          {finished && (
            <div
              style={{
                position: "absolute",
                right: 46,
                top: 152,
                backgroundColor: "rgba(15, 23, 42, 0.94)",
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
                ★ STAGE 01 CLEAR!
              </div>
              <div
                style={{
                  fontFamily: FONT_MONO,
                  fontSize: 18,
                  color: COLORS.texto,
                  marginTop: 4,
                }}
              >
                16 pasos · Run 386 · SUCCEEDED
              </div>
            </div>
          )}
        </div>
      </div>
    </ArcadeShell>
  );
};

function dotStyle(color: string): React.CSSProperties {
  return {
    width: 13,
    height: 13,
    borderRadius: "50%",
    backgroundColor: color,
    display: "inline-block",
  };
}
