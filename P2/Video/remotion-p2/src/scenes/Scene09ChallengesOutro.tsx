import React from "react";
import { Easing, interpolate, useCurrentFrame } from "remotion";
import {
  ArcadeShell,
  HudBadge,
  HudCard,
  SectionHeadline,
} from "../components/ArcadeShell";
import { COLORS, FONT_MONO, NEU } from "../theme";

// 510 frames = 17 s
// 0..270 (9 s): Problemas -> Soluciones
// 270..510 (8 s): MISSION COMPLETE
export const Scene09ChallengesOutro: React.FC = () => {
  const frame = useCurrentFrame();
  const isOutro = frame >= 270;

  return (
    <ArcadeShell
      stageTag={isOutro ? "GAME CLEAR" : "RETROSPECTIVA"}
      stageTitle={isOutro ? "MISSION COMPLETE" : "RETOS Y SOLUCIONES"}
      accentColor={isOutro ? COLORS.verde : COLORS.ambar}
    >
      {!isOutro ? (
        <ChallengesSection />
      ) : (
        <OutroSection frame={frame - 270} />
      )}
    </ArcadeShell>
  );
};

const ChallengesSection: React.FC = () => {
  const items = [
    { icon: "↻", problem: "Bucles", solution: "(pos, rumbo) + BFS", color: COLORS.ambar, delay: 8 },
    { icon: "⚡", problem: "Energía finita", solution: "Poda Manhattan", color: COLORS.verde, delay: 32 },
    { icon: "☁", problem: "Mapa oculto", solution: "Mapa + Fronteras", color: COLORS.purpura, delay: 56 },
    { icon: "⚠", problem: "Fallos HTTP", solution: "GET diagnóstico", color: COLORS.cian, delay: 80 },
  ];

  return (
    <div style={{ flex: 1, display: "flex", flexDirection: "column" }}>
      <SectionHeadline title="Retos y Soluciones" accentColor={COLORS.ambar} />

      <div
        style={{
          flex: 1,
          display: "grid",
          gridTemplateColumns: "1fr 1fr",
          gap: 28,
          alignContent: "center",
        }}
      >
        {items.map((it) => (
          <HudCard key={it.problem} accentColor={it.color} delay={it.delay}>
            <div style={{ display: "flex", alignItems: "center", gap: 22 }}>
              <div
                style={{
                  ...NEU.inset(it.color),
                  width: 72,
                  height: 72,
                  borderRadius: 18,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  fontSize: 36,
                  color: it.color,
                  flexShrink: 0,
                }}
              >
                {it.icon}
              </div>
              <div>
                <div
                  style={{
                    fontFamily: FONT_MONO,
                    fontSize: 22,
                    fontWeight: 700,
                    color: it.color,
                  }}
                >
                  {it.problem}
                </div>
                <div style={{ fontSize: 34, fontWeight: 700, color: COLORS.texto, marginTop: 4 }}>
                  → {it.solution}
                </div>
              </div>
            </div>
          </HudCard>
        ))}
      </div>
    </div>
  );
};

const OutroSection: React.FC<{ readonly frame: number }> = ({ frame }) => {
  const scale = interpolate(frame, [0, 22], [0.88, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

  return (
    <div
      style={{
        flex: 1,
        display: "flex",
        flexDirection: "column",
        justifyContent: "center",
        alignItems: "center",
        textAlign: "center",
        gap: 34,
        scale: `${scale}`,
      }}
    >
      <HudBadge label="★ PRÁCTICA 2 COMPLETADA ★" color={COLORS.verde} delay={4} />

      <div
        style={{
          fontSize: 108,
          fontWeight: 700,
          color: COLORS.texto,
          letterSpacing: -2,
          lineHeight: 1,
        }}
      >
        MISSION <span style={{ color: COLORS.verde }}>COMPLETE</span>
      </div>

      <div
        style={{
          display: "grid",
          gridTemplateColumns: "1fr 1fr 1fr",
          gap: 26,
          width: "100%",
        }}
      >
        <HudCard title="TERMOSTATO" accentColor={COLORS.cian} delay={16}>
          <div style={{ fontFamily: FONT_MONO, fontSize: 36, fontWeight: 700, color: COLORS.cian }}>
            SUCCEEDED
          </div>
        </HudCard>

        <HudCard title="GRID 2D" accentColor={COLORS.verde} delay={26}>
          <div style={{ fontFamily: FONT_MONO, fontSize: 36, fontWeight: 700, color: COLORS.verde }}>
            18 / 18 RETOS
          </div>
        </HudCard>

        <HudCard title="ARQUITECTURA" accentColor={COLORS.purpura} delay={36}>
          <div style={{ fontFamily: FONT_MONO, fontSize: 36, fontWeight: 700, color: COLORS.purpura }}>
            MODULAR
          </div>
        </HudCard>
      </div>

      <div
        style={{
          fontFamily: FONT_MONO,
          fontSize: 26,
          color: COLORS.textoSuave,
        }}
      >
        DBA · UGR · 2026/2027
      </div>
    </div>
  );
};
