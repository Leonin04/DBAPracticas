import React from "react";
import { Easing, interpolate, useCurrentFrame } from "remotion";
import { AgentCycleRing } from "../components/AgentCycleHud";
import {
  ArcadeShell,
  HudBadge,
  SectionHeadline,
} from "../components/ArcadeShell";
import { COLORS, FONT_MONO, NEU } from "../theme";

// 1080 frames = 36 s
// Fase 1 (0..540 f = 18 s): Esquema visual animado de arquitectura modular
// Fase 2 (540..1080 f = 18 s): Ciclo del agente (¿Vivo? -> Percibe -> Piensa -> Ejecuta)
export const Scene02Architecture: React.FC = () => {
  const frame = useCurrentFrame();
  const isCyclePhase = frame >= 540;

  return (
    <ArcadeShell
      stageTag="ARQUITECTURA"
      stageTitle={isCyclePhase ? "CICLO DEL AGENTE" : "DISEÑO MODULAR"}
      accentColor={isCyclePhase ? COLORS.cian : COLORS.purpura}
    >
      <div
        style={{
          display: "flex",
          justifyContent: "space-between",
          alignItems: "flex-start",
        }}
      >
        <SectionHeadline
          title={
            isCyclePhase ? "Ciclo del Agente JADE" : "Organización Modular"
          }
          accentColor={isCyclePhase ? COLORS.cian : COLORS.purpura}
        />

        <div style={{ display: "flex", gap: 12, marginTop: 10 }}>
          <HudBadge
            label="1 · MÓDULOS"
            color={!isCyclePhase ? COLORS.purpura : COLORS.textoSuave}
          />
          <HudBadge
            label="2 · CICLO"
            color={isCyclePhase ? COLORS.cian : COLORS.textoSuave}
          />
        </div>
      </div>

      {!isCyclePhase ? (
        <ArchitectureDiagram frame={frame} />
      ) : (
        <div style={{ flex: 1, display: "flex", alignItems: "center" }}>
          <AgentCycleRing />
        </div>
      )}
    </ArcadeShell>
  );
};

const ArchitectureDiagram: React.FC<{ readonly frame: number }> = ({ frame }) => {
  // Pulsos continuos viajando por las conexiones
  const pulse1 = (frame % 75) / 75;
  const pulse2 = ((frame + 25) % 75) / 75;
  const pulse3 = ((frame + 45) % 75) / 75;

  const box1Op = interpolate(frame, [0, 20], [0, 1], { extrapolateRight: "clamp" });
  const box2Op = interpolate(frame, [40, 65], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" });
  const box3Op = interpolate(frame, [85, 110], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" });
  const box4Op = interpolate(frame, [130, 160], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" });

  // Puntos animados en el SVG (viewBox 1680 x 620)
  const pLabApiX = interpolate(pulse1, [0, 1], [290, 440], { easing: Easing.linear });
  const pApiCoreX = interpolate(pulse2, [0, 1], [740, 880], { easing: Easing.linear });

  const pCoreThermoX = interpolate(pulse3, [0, 1], [1160, 1310], { easing: Easing.linear });
  const pCoreThermoY = interpolate(pulse3, [0, 1], [310, 165], { easing: Easing.linear });
  const pCoreGridY = interpolate(pulse3, [0, 1], [310, 455], { easing: Easing.linear });

  return (
    <div style={{ position: "relative", flex: 1, width: "100%" }}>
      <svg
        viewBox="0 0 1680 620"
        style={{ width: "100%", height: "100%", overflow: "visible" }}
      >
        {/* DBA LAB <-> api/ */}
        <line x1={290} y1={310} x2={440} y2={310} stroke={COLORS.cian} strokeWidth={4} strokeDasharray="10 8" />
        {/* api/ <-> core/ */}
        <line x1={740} y1={310} x2={880} y2={310} stroke={COLORS.ambar} strokeWidth={4} />
        {/* core/ -> termostato/ y grid/ */}
        <path d="M 1160 310 L 1235 310 L 1235 165 L 1310 165" fill="none" stroke={COLORS.cian} strokeWidth={4} />
        <path d="M 1160 310 L 1235 310 L 1235 455 L 1310 455" fill="none" stroke={COLORS.verde} strokeWidth={4} />

        {/* Pulsos de flujo */}
        <circle cx={pLabApiX} cy={310} r={8} fill={COLORS.cian} opacity={box2Op} />
        <circle cx={pApiCoreX} cy={310} r={8} fill={COLORS.ambar} opacity={box3Op} />
        <circle cx={pCoreThermoX} cy={pCoreThermoY} r={8} fill={COLORS.cian} opacity={box4Op} />
        <circle cx={pCoreThermoX} cy={pCoreGridY} r={8} fill={COLORS.verde} opacity={box4Op} />

        {/* Etiquetas sobre flechas */}
        <text x={365} y={288} textAnchor="middle" fill={COLORS.cian} fontSize={19} fontFamily={FONT_MONO} fontWeight={700}>
          HTTP/JSON
        </text>
        <text x={810} y={288} textAnchor="middle" fill={COLORS.ambar} fontSize={19} fontFamily={FONT_MONO} fontWeight={700}>
          RECORDS
        </text>
      </svg>

      {/* NODO 1: DBA LAB REMOTO */}
      <DiagramNode
        leftPct={(155 / 1680) * 100}
        topPct={(310 / 620) * 100}
        width={270}
        title="DBA LAB"
        accent={COLORS.textoSuave}
        opacity={box1Op}
        icon={<CloudIcon />}
        chips={["GET /challenges", "POST /runs", "POST /actions"]}
      />

      {/* NODO 2: api/ */}
      <DiagramNode
        leftPct={(590 / 1680) * 100}
        topPct={(310 / 620) * 100}
        width={300}
        title="api/"
        accent={COLORS.purpura}
        opacity={box2Op}
        icon={<NetworkIcon />}
        chips={["DBALabClient", "DBALabParser", "ControlRun"]}
      />

      {/* NODO 3: core/ */}
      <DiagramNode
        leftPct={(1020 / 1680) * 100}
        topPct={(310 / 620) * 100}
        width={280}
        title="core/"
        accent={COLORS.ambar}
        opacity={box3Op}
        icon={<CoreIcon />}
        chips={["AgenteBaseDBA", "EntornoDBA", "Común 100%"]}
        highlight
      />

      {/* NODO 4A: termostato/ */}
      <DiagramNode
        leftPct={(1485 / 1680) * 100}
        topPct={(165 / 620) * 100}
        width={350}
        title="termostato/"
        accent={COLORS.cian}
        opacity={box4Op}
        icon={<SmallThermoIcon />}
        chips={["Entorno + Estrategia", "VisorTermostato"]}
      />

      {/* NODO 4B: grid/ */}
      <DiagramNode
        leftPct={(1485 / 1680) * 100}
        topPct={(455 / 620) * 100}
        width={350}
        title="grid/"
        accent={COLORS.verde}
        opacity={box4Op}
        icon={<SmallGridIcon />}
        chips={["MapaGrid + BFS", "Híbrida + VisorGrid"]}
      />
    </div>
  );
};

const DiagramNode: React.FC<{
  readonly leftPct: number;
  readonly topPct: number;
  readonly width: number;
  readonly title: string;
  readonly accent: string;
  readonly opacity: number;
  readonly icon: React.ReactNode;
  readonly chips: readonly string[];
  readonly highlight?: boolean;
}> = ({ leftPct, topPct, width, title, accent, opacity, icon, chips, highlight }) => (
  <div
    style={{
      ...(highlight ? NEU.raisedActive(accent) : NEU.raised(accent)),
      position: "absolute",
      left: `${leftPct}%`,
      top: `${topPct}%`,
      translate: "-50% -50%",
      width,
      opacity,
      borderRadius: 22,
      padding: "20px 22px",
    }}
  >
    <div style={{ display: "flex", alignItems: "center", gap: 14, marginBottom: 14 }}>
      {icon}
      <div style={{ fontFamily: FONT_MONO, fontSize: 28, fontWeight: 700, color: accent }}>
        {title}
      </div>
    </div>
    <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
      {chips.map((c) => (
        <div
          key={c}
          style={{
            ...NEU.inset(),
            fontFamily: FONT_MONO,
            fontSize: 19,
            fontWeight: 600,
            color: COLORS.texto,
            borderRadius: 10,
            padding: "7px 12px",
          }}
        >
          {c}
        </div>
      ))}
    </div>
  </div>
);

const CloudIcon = () => (
  <svg width={34} height={34} viewBox="0 0 24 24" fill="none">
    <path d="M6.5 19H18C20.2 19 22 17.2 22 15C22 12.9 20.4 11.2 18.3 11C17.8 7.6 14.9 5 11.4 5C7.6 5 4.5 8 4.5 11.8C2.9 12.4 2 13.9 2 15.6C2 17.5 3.6 19 6.5 19Z" stroke={COLORS.textoSuave} strokeWidth={2} />
  </svg>
);

const NetworkIcon = () => (
  <svg width={34} height={34} viewBox="0 0 24 24" fill="none">
    <path d="M4 7H20M16 3L20 7L16 11M20 17H4M8 13L4 17L8 21" stroke={COLORS.purpura} strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" />
  </svg>
);

const CoreIcon = () => (
  <svg width={34} height={34} viewBox="0 0 24 24" fill="none">
    <polygon points="12,2 21,7 21,17 12,22 3,17 3,7" stroke={COLORS.ambar} strokeWidth={2.2} />
    <circle cx={12} cy={12} r={3.5} fill={COLORS.ambar} />
  </svg>
);

const SmallThermoIcon = () => (
  <svg width={34} height={34} viewBox="0 0 24 24" fill="none">
    <rect x={9} y={2} width={6} height={14} rx={3} stroke={COLORS.cian} strokeWidth={2} />
    <circle cx={12} cy={18} r={4} fill={COLORS.cian} />
  </svg>
);

const SmallGridIcon = () => (
  <svg width={34} height={34} viewBox="0 0 24 24" fill="none">
    <rect x={3} y={3} width={7} height={7} rx={1.5} fill={COLORS.cian} />
    <rect x={14} y={3} width={7} height={7} rx={1.5} fill={COLORS.limiteMuro} />
    <rect x={3} y={14} width={7} height={7} rx={1.5} fill={COLORS.margenVisitada} />
    <rect x={14} y={14} width={7} height={7} rx={1.5} fill={COLORS.verde} />
  </svg>
);
