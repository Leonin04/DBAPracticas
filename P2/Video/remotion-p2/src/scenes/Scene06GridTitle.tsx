import React from "react";
import { Easing, interpolate, useCurrentFrame } from "remotion";
import { ArcadeShell, HudBadge } from "../components/ArcadeShell";
import { COLORS, FONT_MONO } from "../theme";

// 150 frames = 5 s
export const Scene06GridTitle: React.FC = () => {
  const frame = useCurrentFrame();
  const scale = interpolate(frame, [0, 20], [0.9, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

  return (
    <ArcadeShell
      stageTag="STAGE 02"
      stageTitle="GRID 2D"
      accentColor={COLORS.verde}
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
        {/* Icono 4x4 + brújula */}
        <div style={{ display: "flex", alignItems: "center", gap: 36 }}>
          <svg width={128} height={128} viewBox="0 0 80 80" fill="none">
            <rect x={4} y={4} width={16} height={16} rx={3} fill={COLORS.escalaLibre} />
            <rect x={23} y={4} width={16} height={16} rx={3} fill={COLORS.margenVisitada} />
            <rect x={42} y={4} width={16} height={16} rx={3} fill={COLORS.margenVisitada} />
            <rect x={61} y={4} width={16} height={16} rx={3} fill={COLORS.escalaLibre} />
            <rect x={4} y={23} width={16} height={16} rx={3} fill={COLORS.cian} />
            <rect x={23} y={23} width={16} height={16} rx={3} fill={COLORS.limiteMuro} />
            <rect x={42} y={23} width={16} height={16} rx={3} fill={COLORS.limiteMuro} />
            <rect x={61} y={23} width={16} height={16} rx={3} fill={COLORS.escalaLibre} />
            <rect x={4} y={42} width={16} height={16} rx={3} fill={COLORS.fondo} stroke={COLORS.borde} />
            <rect x={23} y={42} width={16} height={16} rx={3} fill={COLORS.limiteMuro} />
            <rect x={42} y={42} width={16} height={16} rx={3} fill={COLORS.escalaLibre} />
            <rect x={61} y={42} width={16} height={16} rx={3} fill={COLORS.verde} />
            <rect x={4} y={61} width={16} height={16} rx={3} fill={COLORS.fondo} stroke={COLORS.borde} />
            <rect x={23} y={61} width={16} height={16} rx={3} fill={COLORS.fondo} stroke={COLORS.borde} />
            <rect x={42} y={61} width={16} height={16} rx={3} fill={COLORS.fondo} stroke={COLORS.borde} />
            <rect x={61} y={61} width={16} height={16} rx={3} fill={COLORS.fondo} stroke={COLORS.borde} />
          </svg>

          <svg width={116} height={116} viewBox="0 0 100 100" fill="none">
            <circle cx={50} cy={50} r={44} stroke={COLORS.borde} strokeWidth={3} />
            <path d="M50 12V34M50 66V88M12 50H34M66 50H88" stroke={COLORS.cian} strokeWidth={4} strokeLinecap="round" />
            <text x={50} y={10} textAnchor="middle" fill={COLORS.verde} fontSize={14} fontFamily={FONT_MONO} fontWeight={700}>N</text>
            <text x={93} y={55} textAnchor="middle" fill={COLORS.texto} fontSize={14} fontFamily={FONT_MONO} fontWeight={700}>E</text>
            <text x={50} y={98} textAnchor="middle" fill={COLORS.texto} fontSize={14} fontFamily={FONT_MONO} fontWeight={700}>S</text>
            <text x={7} y={55} textAnchor="middle" fill={COLORS.texto} fontSize={14} fontFamily={FONT_MONO} fontWeight={700}>O</text>
          </svg>
        </div>

        <div style={{ fontSize: 102, fontWeight: 700, color: COLORS.texto, letterSpacing: -2 }}>
          Navegación <span style={{ color: COLORS.verde }}>Grid 2D</span>
        </div>

        <div style={{ display: "flex", gap: 14, flexWrap: "wrap", justifyContent: "center" }}>
          <HudBadge label="position" color={COLORS.cian} delay={10} />
          <HudBadge label="bumpers" color={COLORS.limiteMuro} delay={18} />
          <HudBadge label="target" color={COLORS.verde} delay={26} />
          <HudBadge label="⚡ ENERGÍA FINITA" color={COLORS.ambar} delay={34} />
          <HudBadge label="☁ MAPA OCULTO" color={COLORS.purpura} delay={42} />
        </div>

        <div style={{ fontFamily: FONT_MONO, fontSize: 26, color: COLORS.verde, fontWeight: 700 }}>
          Choque = FIN · 18 / 18 RETOS
        </div>
      </div>
    </ArcadeShell>
  );
};
