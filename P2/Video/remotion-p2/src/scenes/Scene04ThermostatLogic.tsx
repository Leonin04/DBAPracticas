import React from "react";
import { Easing, interpolate, useCurrentFrame } from "remotion";
import { AgentCycleStrip } from "../components/AgentCycleHud";
import {
  ArcadeShell,
  HudBadge,
  HudCard,
  SectionHeadline,
} from "../components/ArcadeShell";
import { COLORS, FONT_MONO, NEU } from "../theme";

// 1020 frames = 34 s
export const Scene04ThermostatLogic: React.FC = () => {
  const frame = useCurrentFrame();

  const demoTemp = interpolate(
    frame,
    [0, 180, 360, 560, 760, 920, 1020],
    [20.5, 23.6, 21.4, 18.8, 16.4, 19.6, 20.2],
    { extrapolateLeft: "clamp", extrapolateRight: "clamp" }
  );

  const enfriar =
    demoTemp >= 23.0 ? true : demoTemp <= 17.0 ? false : demoTemp > 20.0;

  const zonaActiva: "SUP" | "CEN" | "INF" =
    demoTemp >= 23.0 ? "SUP" : demoTemp <= 17.0 ? "INF" : "CEN";

  // Ciclo del agente visible en bucle de 160 frames (40 f por fase)
  const cycleStep = Math.floor((frame % 160) / 40) as 0 | 1 | 2 | 3;

  const barHeight = 460;
  const tempToY = (t: number) =>
    interpolate(t, [14, 26], [barHeight, 0], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
    });

  const yUpper = tempToY(25);
  const yMargenSup = tempToY(23);
  const yTarget = tempToY(20);
  const yMargenInf = tempToY(17);
  const yLower = tempToY(15);
  const yDemo = tempToY(demoTemp);

  const targetNoteOpacity = interpolate(frame, [720, 750], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const targetNoteScale = interpolate(frame, [720, 755], [0.92, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

  // Flecha animada de perturbación (+ΔT cuando sube, -ΔT cuando baja)
  const deltaY = Math.sin(frame / 10) * 6;
  const isRising = frame < 180 || (frame >= 760 && frame <= 1020);

  return (
    <ArcadeShell
      stageTag="STAGE 01 · ESTRATEGIA"
      stageTitle="MARGEN 20 % + TARGET"
      accentColor={COLORS.cian}
    >
      <SectionHeadline
        title="Control del Termostato"
        accentColor={COLORS.cian}
      />

      <AgentCycleStrip
        activeStep={cycleStep}
        values={[
          "ACTIVE",
          `${demoTemp.toFixed(1)} °C`,
          enfriar ? "ON" : "OFF",
          "1 PASO",
        ]}
      />

      <div
        style={{
          flex: 1,
          minHeight: 0,
          display: "grid",
          gridTemplateColumns: "390px 1fr",
          gap: 36,
          alignItems: "stretch",
        }}
      >
        {/* Termómetro visual */}
        <HudCard
          title="ESCALA [15, 25] °C"
          accentColor={enfriar ? COLORS.cian : COLORS.texto}
          style={{ display: "flex", flexDirection: "column", justifyContent: "space-between" }}
        >
          <div style={{ position: "relative", height: barHeight }}>
            <div
              style={{
                position: "absolute",
                left: 108,
                top: 0,
                width: 76,
                height: barHeight,
                borderRadius: 16,
                overflow: "hidden",
                border: `2px solid ${COLORS.fondoOscuro}`,
                backgroundColor: COLORS.limiteMuro,
              }}
            >
              <div
                style={{
                  position: "absolute",
                  left: 0,
                  right: 0,
                  top: yUpper,
                  height: yLower - yUpper,
                  backgroundColor: COLORS.margenVisitada,
                }}
              />
              <div
                style={{
                  position: "absolute",
                  left: 0,
                  right: 0,
                  top: yMargenSup,
                  height: yMargenInf - yMargenSup,
                  backgroundColor: COLORS.escalaLibre,
                }}
              />
            </div>

            <RefLabel y={yUpper} text="25° MAX" color={COLORS.limiteMuro} />
            <RefLabel y={yMargenSup} text="23° (-20%)" color={COLORS.cian} />
            <RefLabel y={yTarget} text="20° TARGET" color={COLORS.verde} bold />
            <RefLabel y={yMargenInf} text="17° (+20%)" color={COLORS.ambar} />
            <RefLabel y={yLower} text="15° MIN" color={COLORS.limiteMuro} />

            {/* Línea target */}
            <div
              style={{
                position: "absolute",
                left: 98,
                top: yTarget - 2,
                width: 96,
                height: 4,
                backgroundColor: COLORS.verde,
                borderRadius: 4,
              }}
            />

            {/* Indicador móvil */}
            <div
              style={{
                position: "absolute",
                left: 92,
                top: yDemo - 10,
                width: 108,
                height: 20,
                borderRadius: 8,
                backgroundColor: enfriar ? COLORS.cian : COLORS.texto,
                border: `3px solid ${COLORS.fondoOscuro}`,
              }}
            />

            {/* Indicador de perturbación */}
            <div
              style={{
                position: "absolute",
                left: 14,
                top: yDemo - 14 + deltaY,
                fontFamily: FONT_MONO,
                fontSize: 22,
                fontWeight: 700,
                color: isRising ? COLORS.rojo : COLORS.cian,
              }}
            >
              {isRising ? "▲ +ΔT" : "▼ -ΔT"}
            </div>
          </div>

          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              backgroundColor: COLORS.fondo,
              padding: "10px 16px",
              borderRadius: 10,
              border: `1px solid ${COLORS.borde}`,
            }}
          >
            <span style={{ fontFamily: FONT_MONO, fontSize: 28, fontWeight: 700 }}>
              {demoTemp.toFixed(1)} °C
            </span>
            <HudBadge
              label={enfriar ? "● ON" : "○ OFF"}
              color={enfriar ? COLORS.cian : COLORS.textoSuave}
            />
          </div>
        </HudCard>

        {/* Reglas ultra-limpias */}
        <div
          style={{
            display: "flex",
            flexDirection: "column",
            justifyContent: "space-between",
            gap: 16,
          }}
        >
          <HudCard title="MARGEN DE SEGURIDAD (20 %)" accentColor={COLORS.purpura}>
            <div style={{ fontFamily: FONT_MONO, fontSize: 28, fontWeight: 700, color: COLORS.texto }}>
              (25 - 15) × 0.2 = <span style={{ color: COLORS.cian }}>±2.0 °C</span>
            </div>
          </HudCard>

          <RuleRow
            active={zonaActiva === "SUP"}
            accent={COLORS.cian}
            range="≥ 23.0 °C"
            action="FORZAR ON"
          />
          <RuleRow
            active={zonaActiva === "CEN"}
            accent={COLORS.verde}
            range="17.0 – 23.0 °C"
            action="> 20° ON · ≤ 20° OFF"
          />
          <RuleRow
            active={zonaActiva === "INF"}
            accent={COLORS.ambar}
            range="≤ 17.0 °C"
            action="FORZAR OFF"
          />

          <div
            style={{
              opacity: targetNoteOpacity,
              scale: `${targetNoteScale}`,
              backgroundColor: "rgba(251, 191, 36, 0.14)",
              border: `2px solid ${COLORS.ambar}`,
              borderRadius: 14,
              padding: "16px 24px",
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
            }}
          >
            <span style={{ fontFamily: FONT_MONO, fontSize: 27, fontWeight: 700, color: COLORS.ambar }}>
              TARGET ≠ FIN
            </span>
            <HudBadge label="ESPERAR SUCCEEDED" color={COLORS.verde} />
          </div>
        </div>
      </div>
    </ArcadeShell>
  );
};

const RefLabel: React.FC<{
  readonly y: number;
  readonly text: string;
  readonly color: string;
  readonly bold?: boolean;
}> = ({ y, text, color, bold }) => (
  <div
    style={{
      position: "absolute",
      left: 202,
      top: y - 13,
      fontFamily: FONT_MONO,
      fontSize: bold ? 20 : 18,
      fontWeight: bold ? 700 : 600,
      color,
      whiteSpace: "nowrap",
    }}
  >
    {text}
  </div>
);

const RuleRow: React.FC<{
  readonly active: boolean;
  readonly accent: string;
  readonly range: string;
  readonly action: string;
}> = ({ active, accent, range, action }) => (
  <div
    style={{
      ...(active ? NEU.raisedActive(accent) : NEU.raised()),
      borderLeft: `8px solid ${accent}`,
      borderRadius: 18,
      padding: "18px 26px",
      display: "flex",
      justifyContent: "space-between",
      alignItems: "center",
      opacity: active ? 1 : 0.62,
      scale: active ? "1.015" : "1",
    }}
  >
    <div style={{ fontFamily: FONT_MONO, fontSize: 28, fontWeight: 700, color: accent }}>
      {range}
    </div>
    <div style={{ fontSize: 30, fontWeight: 700, color: COLORS.texto }}>
      {action}
    </div>
  </div>
);
