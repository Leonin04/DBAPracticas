import React from "react";
import { Easing, interpolate, useCurrentFrame } from "remotion";
import { ArcadeShell, HudBadge } from "../components/ArcadeShell";
import { COLORS, FONT_MONO } from "../theme";

// 150 frames = 5 s
export const Scene03ThermostatTitle: React.FC = () => {
  const frame = useCurrentFrame();
  const scale = interpolate(frame, [0, 20], [0.9, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

  return (
    <ArcadeShell
      stageTag="STAGE 01"
      stageTitle="TERMOSTATO"
      accentColor={COLORS.cian}
    >
      <div
        style={{
          flex: 1,
          display: "flex",
          flexDirection: "column",
          justifyContent: "center",
          alignItems: "center",
          gap: 28,
          scale: `${scale}`,
        }}
      >
        <svg width={128} height={128} viewBox="0 0 64 64" fill="none">
          <rect x={23} y={5} width={18} height={38} rx={9} stroke={COLORS.cian} strokeWidth={3.5} />
          <circle cx={32} cy={47} r={11.5} fill={COLORS.cian} />
          <rect x={28.5} y={19} width={7} height={24} rx={3.5} fill={COLORS.cian} />
          <line x1={46} y1={14} x2={56} y2={14} stroke={COLORS.limiteMuro} strokeWidth={3.5} strokeLinecap="round" />
          <line x1={46} y1={25} x2={56} y2={25} stroke={COLORS.verde} strokeWidth={3.5} strokeLinecap="round" />
          <line x1={46} y1={36} x2={56} y2={36} stroke={COLORS.margenVisitada} strokeWidth={3.5} strokeLinecap="round" />
        </svg>

        <div style={{ fontSize: 102, fontWeight: 700, color: COLORS.texto, letterSpacing: -2 }}>
          <span style={{ color: COLORS.cian }}>Termostato</span>
        </div>

        <div style={{ display: "flex", gap: 16, flexWrap: "wrap", justifyContent: "center" }}>
          <HudBadge label="temperature" color={COLORS.cian} delay={12} />
          <HudBadge label="limits" color={COLORS.limiteMuro} delay={20} />
          <HudBadge label="target" color={COLORS.verde} delay={28} />
          <HudBadge label="refrigeration.on / off" color={COLORS.purpura} delay={36} />
          <HudBadge label="0 ⚡ ENERGÍA" color={COLORS.ambar} delay={44} />
        </div>

        <div style={{ fontFamily: FONT_MONO, fontSize: 26, color: COLORS.textoSuave }}>
          Mantener [lower, upper]
        </div>
      </div>
    </ArcadeShell>
  );
};
