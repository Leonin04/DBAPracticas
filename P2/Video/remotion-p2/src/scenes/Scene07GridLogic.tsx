import React from "react";
import { interpolate, useCurrentFrame } from "remotion";
import {
  BoltIcon,
  ChipIcon,
  HeartIcon,
  RadarIcon,
} from "../components/AgentCycleHud";
import {
  ArcadeShell,
  HudBadge,
  HudCard,
  SectionHeadline,
} from "../components/ArcadeShell";
import { COLORS, FONT_MONO, NEU } from "../theme";

// 1440 frames = 48 s
// 0..150 (5 s): Ciclo del agente aplicado a Grid
// 150..480 (11 s): Modo 1 · Avance directo (Manhattan)
// 480..930 (15 s): Modo 2 · Rodeo Bug0 + Antibucles
// 930..1320 (13 s): Modo 3 · Exploración por fronteras BFS + Poda energía
// 1320..1440 (4 s): Prioridad por turno
export const Scene07GridLogic: React.FC = () => {
  const frame = useCurrentFrame();

  const phase =
    frame < 150
      ? 0
      : frame < 480
        ? 1
        : frame < 930
          ? 2
          : frame < 1320
            ? 3
            : 4;

  const headlineMap = {
    0: { title: "Ciclo en Grid 2D", color: COLORS.verde },
    1: { title: "Modo 1 · Avance directo", color: COLORS.cian },
    2: { title: "Modo 2 · Rodeo (Bug0)", color: COLORS.ambar },
    3: { title: "Modo 3 · Fronteras BFS", color: COLORS.purpura },
    4: { title: "Prioridad por turno", color: COLORS.verde },
  }[phase];

  return (
    <ArcadeShell
      stageTag="STAGE 02 · ESTRATEGIA"
      stageTitle="NAVEGACIÓN HÍBRIDA"
      accentColor={headlineMap.color}
    >
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start" }}>
        <SectionHeadline title={headlineMap.title} accentColor={headlineMap.color} />
        <div style={{ display: "flex", gap: 10, marginTop: 10 }}>
          <HudBadge label="CICLO" color={phase === 0 ? COLORS.verde : COLORS.textoSuave} />
          <HudBadge label="1 · DIRECTO" color={phase === 1 ? COLORS.cian : COLORS.textoSuave} />
          <HudBadge label="2 · BUG0" color={phase === 2 ? COLORS.ambar : COLORS.textoSuave} />
          <HudBadge label="3 · BFS" color={phase === 3 ? COLORS.purpura : COLORS.textoSuave} />
        </div>
      </div>

      {phase === 0 && <Phase0GridCycle frame={frame} />}
      {phase === 1 && <Phase1Direct frame={frame - 150} />}
      {phase === 2 && <Phase2Bug0 frame={frame - 480} />}
      {phase === 3 && <Phase3Bfs frame={frame - 930} />}
      {phase === 4 && <Phase4Priority frame={frame - 1320} />}
    </ArcadeShell>
  );
};

const Phase0GridCycle: React.FC<{ readonly frame: number }> = ({ frame }) => {
  const active = Math.min(3, Math.floor(frame / 36));
  const cards = [
    { num: "1. ¿VIVO?", val: "ACTIVE", Icon: HeartIcon, color: COLORS.rojo },
    { num: "2. PERCIBE", val: "pos · bumpers · ⚡", Icon: RadarIcon, color: COLORS.cian },
    { num: "3. PIENSA", val: "Directo / Bug0 / BFS", Icon: ChipIcon, color: COLORS.purpura },
    { num: "4. EJECUTA", val: "N / E / S / O", Icon: BoltIcon, color: COLORS.verde },
  ];

  return (
    <div
      style={{
        flex: 1,
        display: "grid",
        gridTemplateColumns: "1fr 44px 1fr 44px 1fr 44px 1fr",
        alignItems: "center",
        gap: 10,
      }}
    >
      {cards.map((c, idx) => {
        const Icon = c.Icon;
        const isActive = idx === active;
        return (
          <React.Fragment key={c.num}>
            <div
              style={{
                ...(isActive ? NEU.raisedActive(c.color) : NEU.raised()),
                height: 360,
                borderRadius: 24,
                padding: "28px 22px",
                display: "flex",
                flexDirection: "column",
                justifyContent: "space-between",
                alignItems: "center",
                textAlign: "center",
                scale: isActive ? "1.04" : "1",
              }}
            >
              <div
                style={{
                  ...NEU.inset(c.color),
                  width: 82,
                  height: 82,
                  borderRadius: 22,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                }}
              >
                <Icon color={c.color} size={42} />
              </div>

              <div style={{ fontFamily: FONT_MONO, fontSize: 32, fontWeight: 700, color: COLORS.texto }}>
                {c.num}
              </div>

              <div
                style={{
                  ...NEU.inset(c.color),
                  fontFamily: FONT_MONO,
                  fontSize: 22,
                  fontWeight: 700,
                  color: c.color,
                  padding: "10px 14px",
                  borderRadius: 12,
                  width: "100%",
                }}
              >
                {c.val}
              </div>
            </div>

            {idx < 3 && (
              <div
                style={{
                  textAlign: "center",
                  fontFamily: FONT_MONO,
                  fontSize: 34,
                  fontWeight: 700,
                  color: idx === active ? c.color : COLORS.textoSuave,
                }}
              >
                →
              </div>
            )}
          </React.Fragment>
        );
      })}
    </div>
  );
};

const Phase1Direct: React.FC<{ readonly frame: number }> = ({ frame }) => {
  const path = [
    { x: 1, y: 3 },
    { x: 2, y: 3 },
    { x: 3, y: 3 },
    { x: 4, y: 3 },
    { x: 4, y: 2 },
    { x: 4, y: 1 },
  ];
  const step = Math.min(path.length - 1, Math.floor(frame / 50));
  const agent = path[step];
  const goal = { x: 4, y: 1 };
  const manhattan = Math.abs(agent.x - goal.x) + Math.abs(agent.y - goal.y);

  return (
    <div
      style={{
        flex: 1,
        display: "grid",
        gridTemplateColumns: "1.15fr 1fr",
        gap: 36,
        alignItems: "center",
      }}
    >
      <MiniGrid
        cols={6}
        rows={5}
        agent={agent}
        goal={goal}
        visited={path.slice(0, step)}
        pathArrows={path.slice(0, step + 1)}
        walls={[]}
        accent={COLORS.cian}
      />

      <div style={{ display: "flex", flexDirection: "column", gap: 24 }}>
        <HudCard title="MANHATTAN" accentColor={COLORS.cian}>
          <div style={{ fontFamily: FONT_MONO, fontSize: 64, fontWeight: 700, color: COLORS.cian }}>
            d = {manhattan}
          </div>
        </HudCard>

        <HudCard title="REGLA" accentColor={COLORS.verde}>
          <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
            <HudBadge label="✓ LIBRE + NO VISITADA" color={COLORS.verde} />
            <HudBadge label="↓ REDUCE MANHATTAN" color={COLORS.cian} />
          </div>
        </HudCard>
      </div>
    </div>
  );
};

const Phase2Bug0: React.FC<{ readonly frame: number }> = ({ frame }) => {
  const walls = [
    { x: 3, y: 1 },
    { x: 3, y: 2 },
    { x: 3, y: 3 },
  ];
  const path = [
    { x: 1, y: 2 },
    { x: 2, y: 2 }, // contacto d0 = 3
    { x: 2, y: 1 },
    { x: 2, y: 0 },
    { x: 3, y: 0 },
    { x: 4, y: 0 }, // salida d < d0
    { x: 4, y: 1 },
    { x: 4, y: 2 },
  ];
  const step = Math.min(path.length - 1, Math.floor(frame / 52));
  const agent = path[step];
  const goal = { x: 4, y: 2 };
  const inRodeo = step >= 1 && step <= 4;
  const loopOpacity = interpolate(frame, [260, 290], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });

  return (
    <div
      style={{
        flex: 1,
        display: "grid",
        gridTemplateColumns: "1.15fr 1fr",
        gap: 36,
        alignItems: "center",
      }}
    >
      <MiniGrid
        cols={6}
        rows={5}
        agent={agent}
        goal={goal}
        visited={path.slice(0, step)}
        pathArrows={path.slice(0, step + 1)}
        walls={walls}
        accent={inRodeo ? COLORS.ambar : COLORS.verde}
      />

      <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
        <HudCard
          title="MODO ACTIVO"
          accentColor={inRodeo ? COLORS.ambar : COLORS.verde}
        >
          <div style={{ fontSize: 38, fontWeight: 700, color: COLORS.texto }}>
            {step === 0
              ? "Avance directo"
              : inRodeo
                ? "Mano derecha · d₀ = 3"
                : "Salida (d < d₀)"}
          </div>
        </HudCard>

        <HudCard title="SALIR DEL RODEO" accentColor={COLORS.cian}>
          <div style={{ fontFamily: FONT_MONO, fontSize: 25, fontWeight: 700, color: COLORS.cian }}>
            pasos ≥ 2 · d &lt; d₀ · lateral libre
          </div>
        </HudCard>

        <div
          style={{
            opacity: loopOpacity,
            backgroundColor: "rgba(248, 113, 113, 0.14)",
            border: `2px solid ${COLORS.rojo}`,
            borderRadius: 14,
            padding: "18px 24px",
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
          }}
        >
          <span style={{ fontFamily: FONT_MONO, fontSize: 26, fontWeight: 700, color: COLORS.rojo }}>
            ↻ (pos, rumbo)
          </span>
          <HudBadge label="SALTO → BFS" color={COLORS.purpura} />
        </div>
      </div>
    </div>
  );
};

const Phase3Bfs: React.FC<{ readonly frame: number }> = ({ frame }) => {
  const waveRadius = Math.min(4, Math.floor(frame / 65) + 1);
  const walls = [
    { x: 2, y: 1 },
    { x: 2, y: 2 },
    { x: 2, y: 3 },
  ];
  const distances: Record<string, number> = {
    "1,2": 0,
    "1,1": 1,
    "1,3": 1,
    "0,2": 1,
    "0,1": 2,
    "0,3": 2,
    "1,0": 2,
    "1,4": 2,
    "2,0": 3,
  };

  const revealed = Object.entries(distances)
    .filter(([, d]) => d <= waveRadius)
    .map(([k]) => {
      const [x, y] = k.split(",").map(Number);
      return { x, y };
    });

  const frontiers = [
    { x: 2, y: 0 },
    { x: 1, y: 4 },
  ];

  return (
    <div
      style={{
        flex: 1,
        display: "grid",
        gridTemplateColumns: "1.15fr 1fr",
        gap: 36,
        alignItems: "center",
      }}
    >
      <MiniGrid
        cols={6}
        rows={5}
        agent={{ x: 1, y: 2 }}
        goal={{ x: 4, y: 2 }}
        visited={revealed}
        walls={walls}
        frontiers={waveRadius >= 2 ? frontiers : []}
        bfsLabels={distances}
        waveRadius={waveRadius}
        fog
        accent={COLORS.purpura}
      />

      <div style={{ display: "flex", flexDirection: "column", gap: 22 }}>
        <HudCard title="ONDA BFS" accentColor={COLORS.purpura}>
          <div style={{ fontSize: 34, fontWeight: 700, color: COLORS.texto }}>
            Libre + vecina desconocida = <span style={{ color: COLORS.purpura }}>F</span>
          </div>
        </HudCard>

        <HudCard title="PODA ENERGÉTICA" accentColor={COLORS.verde}>
          <div style={{ fontFamily: FONT_MONO, fontSize: 30, fontWeight: 700, color: COLORS.verde }}>
            pasos + d(F, M) ≤ ⚡
          </div>
        </HudCard>
      </div>
    </div>
  );
};

const Phase4Priority: React.FC<{ readonly frame: number }> = ({ frame }) => {
  const nodes = [
    { num: "01", title: "BFS Meta", color: COLORS.verde },
    { num: "02", title: "Directo", color: COLORS.cian },
    { num: "03", title: "Rodeo Bug0", color: COLORS.ambar },
    { num: "04", title: "BFS Frontera", color: COLORS.purpura },
  ];

  return (
    <div
      style={{
        flex: 1,
        display: "grid",
        gridTemplateColumns: "1fr 42px 1fr 42px 1fr 42px 1fr",
        alignItems: "center",
        gap: 10,
      }}
    >
      {nodes.map((n, idx) => {
        const op = interpolate(frame, [idx * 12, idx * 12 + 16], [0, 1], {
          extrapolateLeft: "clamp",
          extrapolateRight: "clamp",
        });
        return (
          <React.Fragment key={n.num}>
            <div
              style={{
                ...NEU.raised(n.color),
                opacity: op,
                height: 240,
                borderRadius: 22,
                padding: 24,
                display: "flex",
                flexDirection: "column",
                justifyContent: "space-between",
                alignItems: "center",
                textAlign: "center",
              }}
            >
              <div style={{ fontFamily: FONT_MONO, fontSize: 44, fontWeight: 700, color: n.color }}>
                {n.num}
              </div>
              <div style={{ fontSize: 32, fontWeight: 700, color: COLORS.texto }}>
                {n.title}
              </div>
            </div>

            {idx < 3 && (
              <div
                style={{
                  textAlign: "center",
                  fontFamily: FONT_MONO,
                  fontSize: 32,
                  fontWeight: 700,
                  color: COLORS.textoSuave,
                }}
              >
                →
              </div>
            )}
          </React.Fragment>
        );
      })}
    </div>
  );
};

const MiniGrid: React.FC<{
  readonly cols: number;
  readonly rows: number;
  readonly agent: { readonly x: number; readonly y: number };
  readonly goal: { readonly x: number; readonly y: number };
  readonly visited: readonly { readonly x: number; readonly y: number }[];
  readonly pathArrows?: readonly { readonly x: number; readonly y: number }[];
  readonly walls: readonly { readonly x: number; readonly y: number }[];
  readonly frontiers?: readonly { readonly x: number; readonly y: number }[];
  readonly bfsLabels?: Record<string, number>;
  readonly waveRadius?: number;
  readonly fog?: boolean;
  readonly accent: string;
}> = ({
  cols,
  rows,
  agent,
  goal,
  visited,
  pathArrows = [],
  walls,
  frontiers = [],
  bfsLabels,
  waveRadius = 0,
  fog = false,
  accent,
}) => {
  const has = (list: readonly { readonly x: number; readonly y: number }[], x: number, y: number) =>
    list.some((p) => p.x === x && p.y === y);

  // Flechas SVG dibujando el recorrido
  const cellW = 100;
  const gap = 10;
  const totalW = cols * cellW + (cols - 1) * gap;
  const totalH = rows * cellW + (rows - 1) * gap;
  const center = (p: { readonly x: number; readonly y: number }) => ({
    cx: p.x * (cellW + gap) + cellW / 2,
    cy: p.y * (cellW + gap) + cellW / 2,
  });

  return (
    <div
      style={{
        ...NEU.raised(accent),
        position: "relative",
        borderRadius: 22,
        padding: 26,
      }}
    >
      <div
        style={{
          position: "relative",
          display: "grid",
          gridTemplateColumns: `repeat(${cols}, 1fr)`,
          gap: 10,
        }}
      >
        {Array.from({ length: rows * cols }).map((_, idx) => {
          const x = idx % cols;
          const y = Math.floor(idx / cols);
          const isA = agent.x === x && agent.y === y;
          const isM = goal.x === x && goal.y === y;
          const isW = has(walls, x, y);
          const isV = has(visited, x, y);
          const isF = has(frontiers, x, y);
          const bfsDist = bfsLabels?.[`${x},${y}`];
          const showDist =
            bfsDist !== undefined && bfsDist > 0 && bfsDist <= waveRadius && !isF;

          let bg: string = fog ? COLORS.fondo : COLORS.escalaLibre;
          if (isW) bg = COLORS.limiteMuro;
          else if (isV) bg = COLORS.margenVisitada;
          if (isM) bg = COLORS.verde;
          if (isA) bg = COLORS.cian;

          return (
            <div
              key={`${x}-${y}`}
              style={{
                height: 92,
                borderRadius: 10,
                backgroundColor: bg,
                border: isF ? `3px dashed ${COLORS.purpura}` : `1px solid ${COLORS.fondoOscuro}`,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                fontFamily: FONT_MONO,
                fontSize: 32,
                fontWeight: 700,
                color: isA || isM ? COLORS.fondoOscuro : isF ? COLORS.purpura : COLORS.texto,
              }}
            >
              {isA ? "A" : isM ? "M" : isF ? "F" : showDist ? bfsDist : ""}
            </div>
          );
        })}

        {pathArrows.length > 1 && (
          <svg
            viewBox={`0 0 ${totalW} ${totalH}`}
            style={{
              position: "absolute",
              inset: 0,
              width: "100%",
              height: "100%",
              pointerEvents: "none",
            }}
          >
            <polyline
              fill="none"
              stroke={COLORS.cian}
              strokeWidth={6}
              strokeLinecap="round"
              strokeLinejoin="round"
              opacity={0.75}
              points={pathArrows
                .map((p) => {
                  const { cx, cy } = center(p);
                  return `${cx},${cy}`;
                })
                .join(" ")}
            />
          </svg>
        )}
      </div>
    </div>
  );
};
