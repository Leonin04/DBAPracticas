import React from "react";
import { Easing, interpolate, useCurrentFrame } from "remotion";
import { ArcadeShell, HudBadge, HudCard } from "../components/ArcadeShell";
import { COLORS, FONT_MONO } from "../theme";

// 300 frames = 10 s
export const Scene01Intro: React.FC = () => {
  const frame = useCurrentFrame();

  const pressOpacity = interpolate(frame % 36, [0, 18, 36], [1, 0.35, 1]);
  const heroScale = interpolate(frame, [6, 26], [0.92, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });
  const heroOpacity = interpolate(frame, [4, 22], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });

  return (
    <ArcadeShell
      stageTag="PRESS START"
      stageTitle="PRÁCTICA 2"
      accentColor={COLORS.cian}
      showHeader={false}
    >
      <div
        style={{
          flex: 1,
          display: "flex",
          flexDirection: "column",
          justifyContent: "space-between",
          paddingTop: 18,
          paddingBottom: 14,
        }}
      >
        <div
          style={{
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
          }}
        >
          <div
            style={{
              fontFamily: FONT_MONO,
              fontSize: 22,
              fontWeight: 700,
              color: COLORS.ambar,
              letterSpacing: 2,
              opacity: pressOpacity,
            }}
          >
            ▶ PRESS START · DBA LAB
          </div>
          <div
            style={{
              fontFamily: FONT_MONO,
              fontSize: 22,
              color: COLORS.textoSuave,
            }}
          >
            UGR · 2026/2027
          </div>
        </div>

        {/* Bloque central */}
        <div
          style={{
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            textAlign: "center",
            opacity: heroOpacity,
            scale: `${heroScale}`,
          }}
        >
          <div style={{ display: "flex", gap: 16, marginBottom: 28 }}>
            <HudBadge label="JAVA 21" color={COLORS.cian} delay={10} />
            <HudBadge label="JADE 4.6" color={COLORS.verde} delay={20} />
            <HudBadge label="REST / JSON" color={COLORS.purpura} delay={30} />
          </div>

          <div
            style={{
              fontSize: 110,
              fontWeight: 700,
              lineHeight: 1.02,
              letterSpacing: -2,
              color: COLORS.texto,
            }}
          >
            Agentes en <span style={{ color: COLORS.cian }}>DBA Lab</span>
          </div>

          <div
            style={{
              marginTop: 16,
              fontSize: 34,
              fontWeight: 600,
              color: COLORS.textoSuave,
              fontFamily: FONT_MONO,
            }}
          >
            Práctica 2 · Percepción y Acción
          </div>
        </div>

        {/* Dos tarjetas icónicas */}
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "1fr 1fr",
            gap: 32,
          }}
        >
          <HudCard title="STAGE 01" accentColor={COLORS.cian} delay={45}>
            <div style={{ display: "flex", alignItems: "center", gap: 26 }}>
              <ThermoIcon />
              <div>
                <div style={{ fontSize: 40, fontWeight: 700, color: COLORS.texto }}>
                  Termostato
                </div>
                <div
                  style={{
                    fontFamily: FONT_MONO,
                    fontSize: 23,
                    color: COLORS.cian,
                    marginTop: 6,
                  }}
                >
                  Margen 20 % · Target
                </div>
              </div>
            </div>
          </HudCard>

          <HudCard title="STAGE 02" accentColor={COLORS.verde} delay={65}>
            <div style={{ display: "flex", alignItems: "center", gap: 26 }}>
              <MiniMazeIcon />
              <div>
                <div style={{ fontSize: 40, fontWeight: 700, color: COLORS.texto }}>
                  Grid 2D
                </div>
                <div
                  style={{
                    fontFamily: FONT_MONO,
                    fontSize: 23,
                    color: COLORS.verde,
                    marginTop: 6,
                  }}
                >
                  Directo · Bug0 · BFS
                </div>
              </div>
            </div>
          </HudCard>
        </div>
      </div>
    </ArcadeShell>
  );
};

const ThermoIcon: React.FC = () => (
  <svg width={74} height={74} viewBox="0 0 64 64" fill="none">
    <rect x={23} y={6} width={18} height={38} rx={9} stroke={COLORS.cian} strokeWidth={3.5} />
    <circle cx={32} cy={47} r={11} fill={COLORS.cian} />
    <rect x={28.5} y={20} width={7} height={24} rx={3.5} fill={COLORS.cian} />
    <line x1={46} y1={16} x2={54} y2={16} stroke={COLORS.limiteMuro} strokeWidth={3} strokeLinecap="round" />
    <line x1={46} y1={27} x2={54} y2={27} stroke={COLORS.verde} strokeWidth={3} strokeLinecap="round" />
    <line x1={46} y1={38} x2={54} y2={38} stroke={COLORS.margenVisitada} strokeWidth={3} strokeLinecap="round" />
  </svg>
);

const MiniMazeIcon: React.FC = () => (
  <svg width={74} height={74} viewBox="0 0 64 64" fill="none">
    <rect x={6} y={6} width={16} height={16} rx={3} fill={COLORS.cian} />
    <rect x={24} y={6} width={16} height={16} rx={3} fill={COLORS.margenVisitada} />
    <rect x={42} y={6} width={16} height={16} rx={3} fill={COLORS.escalaLibre} />
    <rect x={6} y={24} width={16} height={16} rx={3} fill={COLORS.escalaLibre} />
    <rect x={24} y={24} width={16} height={16} rx={3} fill={COLORS.limiteMuro} />
    <rect x={42} y={24} width={16} height={16} rx={3} fill={COLORS.margenVisitada} />
    <rect x={6} y={42} width={16} height={16} rx={3} fill={COLORS.escalaLibre} />
    <rect x={24} y={42} width={16} height={16} rx={3} fill={COLORS.limiteMuro} />
    <rect x={42} y={42} width={16} height={16} rx={3} fill={COLORS.verde} />
  </svg>
);
