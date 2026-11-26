import React from "react";
import { Easing, interpolate, useCurrentFrame } from "remotion";
import { COLORS, FONT_MONO, NEU } from "../theme";

export const HeartIcon: React.FC<{ readonly color: string; readonly size?: number }> = ({
  color,
  size = 24,
}) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
    <path
      d="M12 20.5C12 20.5 4 14.8 4 8.8C4 6.1 6.1 4 8.7 4C10.3 4 11.4 4.8 12 5.9C12.6 4.8 13.7 4 15.3 4C17.9 4 20 6.1 20 8.8C20 14.8 12 20.5 12 20.5Z"
      stroke={color}
      strokeWidth={2.3}
      strokeLinejoin="round"
    />
  </svg>
);

export const RadarIcon: React.FC<{ readonly color: string; readonly size?: number }> = ({
  color,
  size = 24,
}) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
    <circle cx={12} cy={12} r={8.5} stroke={color} strokeWidth={2.2} />
    <circle cx={12} cy={12} r={4} stroke={color} strokeWidth={2.2} />
    <circle cx={12} cy={12} r={1.6} fill={color} />
    <line x1={12} y1={12} x2={18} y2={6} stroke={color} strokeWidth={2.2} strokeLinecap="round" />
  </svg>
);

export const ChipIcon: React.FC<{ readonly color: string; readonly size?: number }> = ({
  color,
  size = 24,
}) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
    <rect x={6} y={6} width={12} height={12} rx={3} stroke={color} strokeWidth={2.2} />
    <rect x={9.5} y={9.5} width={5} height={5} rx={1} fill={color} />
    <path
      d="M9 2V6M15 2V6M9 18V22M15 18V22M2 9H6M2 15H6M18 9H22M18 15H22"
      stroke={color}
      strokeWidth={2}
      strokeLinecap="round"
    />
  </svg>
);

export const BoltIcon: React.FC<{ readonly color: string; readonly size?: number }> = ({
  color,
  size = 24,
}) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
    <path
      d="M13 2L5 13H11.5L10.5 22L19 10.5H12.5L13 2Z"
      stroke={color}
      strokeWidth={2.2}
      strokeLinejoin="round"
    />
  </svg>
);

const STEP_META = [
  { num: "1", label: "¿VIVO?", color: COLORS.rojo, Icon: HeartIcon },
  { num: "2", label: "PERCIBE", color: COLORS.cian, Icon: RadarIcon },
  { num: "3", label: "PIENSA", color: COLORS.purpura, Icon: ChipIcon },
  { num: "4", label: "EJECUTA", color: COLORS.verde, Icon: BoltIcon },
] as const;

export const AgentCycleStrip: React.FC<{
  readonly activeStep: 0 | 1 | 2 | 3;
  readonly values?: readonly [string, string, string, string];
  readonly compact?: boolean;
}> = ({ activeStep, values, compact = false }) => {
  return (
    <div
      style={{
        display: "grid",
        gridTemplateColumns: "1fr 26px 1fr 26px 1fr 26px 1fr",
        alignItems: "center",
        gap: 6,
        marginBottom: compact ? 10 : 18,
      }}
    >
      {STEP_META.map((step, idx) => {
        const isActive = idx === activeStep;
        const Icon = step.Icon;
        const val = values?.[idx];

        return (
          <React.Fragment key={step.num}>
            <div
              style={{
                ...(isActive ? NEU.raisedActive(step.color) : NEU.raised()),
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                borderRadius: 14,
                padding: compact ? "8px 14px" : "11px 18px",
                opacity: isActive ? 1 : 0.62,
                scale: isActive ? "1.02" : "1",
              }}
            >
              <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                <Icon color={step.color} size={compact ? 20 : 24} />
                <span
                  style={{
                    fontFamily: FONT_MONO,
                    fontSize: compact ? 19 : 22,
                    fontWeight: 700,
                    color: isActive ? COLORS.texto : COLORS.textoSuave,
                  }}
                >
                  {step.num}. {step.label}
                </span>
              </div>

              {val && (
                <span
                  style={{
                    ...NEU.inset(`${step.color}55`),
                    fontFamily: FONT_MONO,
                    fontSize: compact ? 17 : 19,
                    fontWeight: 700,
                    color: step.color,
                    padding: "3px 10px",
                    borderRadius: 8,
                  }}
                >
                  {val}
                </span>
              )}
            </div>

            {idx < 3 && (
              <div
                style={{
                  textAlign: "center",
                  fontFamily: FONT_MONO,
                  fontSize: 22,
                  fontWeight: 700,
                  color: idx === activeStep ? step.color : COLORS.textoSuave,
                  opacity: idx === activeStep ? 1 : 0.45,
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

export const AgentCycleRing: React.FC = () => {
  const frame = useCurrentFrame();
  const local = frame % 240;
  const activeIdx = Math.floor(local / 60) as 0 | 1 | 2 | 3;
  const segProgress = (local % 60) / 60;

  const centers = [
    { x: 430, y: 125 },
    { x: 1150, y: 125 },
    { x: 1150, y: 405 },
    { x: 430, y: 405 },
  ];

  const curr = centers[activeIdx];
  const next = centers[(activeIdx + 1) % 4];
  const pulseX = interpolate(segProgress, [0, 1], [curr.x, next.x], {
    easing: Easing.inOut(Easing.quad),
  });
  const pulseY = interpolate(segProgress, [0, 1], [curr.y, next.y], {
    easing: Easing.inOut(Easing.quad),
  });

  const nodes = [
    { ...STEP_META[0], sub: "entorno.isActivo()", cx: 430, cy: 125 },
    { ...STEP_META[1], sub: "Sensores HTTP", cx: 1150, cy: 125 },
    { ...STEP_META[2], sub: "Estrategia local", cx: 1150, cy: 405 },
    { ...STEP_META[3], sub: "Acción + Estado", cx: 430, cy: 405 },
  ];

  return (
    <div style={{ position: "relative", width: "100%", height: 550 }}>
      <svg
        viewBox="0 0 1560 540"
        style={{ width: "100%", height: "100%", overflow: "visible" }}
      >
        <rect
          x={430}
          y={125}
          width={720}
          height={280}
          rx={24}
          fill="none"
          stroke={COLORS.inset}
          strokeWidth={10}
        />
        <rect
          x={430}
          y={125}
          width={720}
          height={280}
          rx={24}
          fill="none"
          stroke="rgba(156, 168, 199, 0.25)"
          strokeWidth={3}
        />

        <line
          x1={curr.x}
          y1={curr.y}
          x2={next.x}
          y2={next.y}
          stroke={STEP_META[activeIdx].color}
          strokeWidth={6}
          strokeLinecap="round"
        />

        <text x={790} y={104} textAnchor="middle" fill={COLORS.cian} fontSize={22} fontFamily={FONT_MONO} fontWeight={700}>
          ACTIVE ━━▶
        </text>
        <text x={1182} y={272} textAnchor="start" fill={COLORS.purpura} fontSize={22} fontFamily={FONT_MONO} fontWeight={700}>
          ▼ DATOS
        </text>
        <text x={790} y={450} textAnchor="middle" fill={COLORS.verde} fontSize={22} fontFamily={FONT_MONO} fontWeight={700}>
          ◀━━ DECISIÓN
        </text>
        <text x={396} y={272} textAnchor="end" fill={COLORS.rojo} fontSize={22} fontFamily={FONT_MONO} fontWeight={700}>
          NUEVO TURNO ▲
        </text>

        <path
          d="M 270 125 L 155 125"
          stroke={COLORS.rojo}
          strokeWidth={4}
          strokeDasharray="8 6"
        />
        <rect
          x={14}
          y={80}
          width={146}
          height={90}
          rx={16}
          fill={COLORS.inset}
          stroke={COLORS.rojo}
          strokeWidth={2.5}
        />
        <text x={87} y={118} textAnchor="middle" fill={COLORS.rojo} fontSize={20} fontFamily={FONT_MONO} fontWeight={700}>
          NO
        </text>
        <text x={87} y={148} textAnchor="middle" fill={COLORS.texto} fontSize={20} fontFamily={FONT_MONO} fontWeight={700}>
          doDelete()
        </text>

        <circle cx={pulseX} cy={pulseY} r={15} fill={STEP_META[activeIdx].color} opacity={0.35} />
        <circle cx={pulseX} cy={pulseY} r={8} fill={STEP_META[activeIdx].color} />
      </svg>

      {nodes.map((node, idx) => {
        const isActive = idx === activeIdx;
        const Icon = node.Icon;
        return (
          <div
            key={node.num}
            style={{
              ...(isActive ? NEU.raisedActive(node.color) : NEU.raised()),
              position: "absolute",
              left: `${(node.cx / 1560) * 100}%`,
              top: `${(node.cy / 540) * 100}%`,
              translate: "-50% -50%",
              width: 345,
              borderRadius: 22,
              padding: "20px 26px",
              scale: isActive ? "1.06" : "1",
              display: "flex",
              alignItems: "center",
              gap: 18,
            }}
          >
            <div
              style={{
                ...NEU.inset(node.color),
                width: 60,
                height: 60,
                borderRadius: 16,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                flexShrink: 0,
              }}
            >
              <Icon color={node.color} size={32} />
            </div>
            <div>
              <div
                style={{
                  fontFamily: FONT_MONO,
                  fontSize: 30,
                  fontWeight: 700,
                  color: COLORS.texto,
                }}
              >
                {node.num}. {node.label}
              </div>
              <div
                style={{
                  fontFamily: FONT_MONO,
                  fontSize: 20,
                  color: node.color,
                  marginTop: 4,
                }}
              >
                {node.sub}
              </div>
            </div>
          </div>
        );
      })}
    </div>
  );
};
