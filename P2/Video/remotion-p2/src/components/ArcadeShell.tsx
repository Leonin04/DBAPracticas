import React from "react";
import {
  AbsoluteFill,
  Easing,
  interpolate,
  useCurrentFrame,
  useVideoConfig,
} from "remotion";
import { COLORS, FONT_MONO, FONT_SANS, NEU } from "../theme";

type ArcadeShellProps = {
  readonly stageTag: string;
  readonly stageTitle?: string;
  readonly accentColor?: string;
  readonly showHeader?: boolean;
  readonly children: React.ReactNode;
};

export const ArcadeShell: React.FC<ArcadeShellProps> = ({
  stageTag,
  stageTitle,
  accentColor = COLORS.cian,
  showHeader = true,
  children,
}) => {
  const frame = useCurrentFrame();
  const { durationInFrames } = useVideoConfig();

  const progressPct = interpolate(
    frame,
    [0, Math.max(1, durationInFrames - 1)],
    [0, 100],
    {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
    }
  );

  return (
    <AbsoluteFill
      style={{
        backgroundColor: COLORS.fondoOscuro,
        fontFamily: FONT_SANS,
        color: COLORS.texto,
        overflow: "hidden",
      }}
    >
      {/* Iluminación ambiental retro-arcade suave */}
      <AbsoluteFill
        style={{
          background:
            "radial-gradient(circle at 15% 12%, rgba(76, 201, 240, 0.10), transparent 45%), radial-gradient(circle at 86% 88%, rgba(255, 94, 126, 0.08), transparent 45%)",
        }}
      />

      {/* Textura sutil dot-matrix retro */}
      <AbsoluteFill
        style={{
          backgroundImage:
            "radial-gradient(rgba(156, 168, 199, 0.14) 1px, transparent 1px)",
          backgroundSize: "32px 32px",
          opacity: 0.55,
        }}
      />

      {/* Scanlines CRT ultra-sutiles */}
      <AbsoluteFill
        style={{
          backgroundImage:
            "repeating-linear-gradient(0deg, rgba(0,0,0,0.12) 0px, rgba(0,0,0,0.12) 1px, transparent 1px, transparent 4px)",
          opacity: 0.25,
          pointerEvents: "none",
        }}
      />

      {/* Marco neumórfico sutil */}
      <div
        style={{
          position: "absolute",
          inset: 22,
          borderRadius: 28,
          border: "1px solid rgba(255, 255, 255, 0.05)",
          boxShadow:
            "inset 3px 3px 8px rgba(48, 55, 88, 0.35), inset -4px -4px 10px rgba(7, 9, 17, 0.7)",
          pointerEvents: "none",
        }}
      />

      {/* Cabecera HUD superior */}
      {showHeader && (
        <div
          style={{
            position: "absolute",
            top: 38,
            left: 84,
            right: 84,
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
          }}
        >
          <div style={{ display: "flex", alignItems: "center", gap: 18 }}>
            <div
              style={{
                ...NEU.raised(accentColor),
                fontFamily: FONT_MONO,
                fontSize: 19,
                fontWeight: 700,
                letterSpacing: 1.5,
                color: accentColor,
                padding: "7px 18px",
                borderRadius: 12,
                display: "flex",
                alignItems: "center",
                gap: 10,
              }}
            >
              <span
                style={{
                  width: 9,
                  height: 9,
                  borderRadius: "50%",
                  backgroundColor: accentColor,
                  boxShadow: `0 0 10px ${accentColor}`,
                  display: "inline-block",
                }}
              />
              {stageTag}
            </div>
            {stageTitle && (
              <div
                style={{
                  fontFamily: FONT_MONO,
                  fontSize: 20,
                  fontWeight: 600,
                  color: COLORS.textoSuave,
                  letterSpacing: 0.6,
                }}
              >
                {stageTitle}
              </div>
            )}
          </div>

          <div style={{ display: "flex", alignItems: "center", gap: 16 }}>
            <div
              style={{
                fontFamily: FONT_MONO,
                fontSize: 18,
                color: COLORS.textoSuave,
              }}
            >
              DBA LAB · UGR
            </div>
            <div
              style={{
                ...NEU.inset(),
                width: 170,
                height: 12,
                borderRadius: 99,
                padding: 2,
                overflow: "hidden",
              }}
            >
              <div
                style={{
                  width: `${progressPct}%`,
                  height: "100%",
                  borderRadius: 99,
                  backgroundColor: accentColor,
                  boxShadow: `0 0 10px ${accentColor}`,
                }}
              />
            </div>
          </div>
        </div>
      )}

      {/* Área segura principal */}
      <div
        style={{
          position: "absolute",
          top: showHeader ? 104 : 74,
          left: 84,
          right: 84,
          bottom: 60,
          display: "flex",
          flexDirection: "column",
        }}
      >
        {children}
      </div>
    </AbsoluteFill>
  );
};

export const HudBadge: React.FC<{
  readonly label: string;
  readonly color?: string;
  readonly delay?: number;
}> = ({ label, color = COLORS.cian, delay = 0 }) => {
  const frame = useCurrentFrame();
  const opacity = interpolate(frame, [delay, delay + 12], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const scale = interpolate(frame, [delay, delay + 14], [0.9, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

  return (
    <div
      style={{
        ...NEU.inset(`${color}66`),
        display: "inline-flex",
        alignItems: "center",
        gap: 10,
        padding: "8px 18px",
        borderRadius: 999,
        fontFamily: FONT_MONO,
        fontSize: 21,
        fontWeight: 700,
        color,
        opacity,
        scale: `${scale}`,
      }}
    >
      {label}
    </div>
  );
};

export const HudCard: React.FC<{
  readonly title?: string;
  readonly accentColor?: string;
  readonly delay?: number;
  readonly style?: React.CSSProperties;
  readonly children: React.ReactNode;
}> = ({
  title,
  accentColor = COLORS.cian,
  delay = 0,
  style,
  children,
}) => {
  const frame = useCurrentFrame();
  const opacity = interpolate(frame, [delay, delay + 14], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const yOffset = interpolate(frame, [delay, delay + 16], [16, 0], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

  return (
    <div
      style={{
        ...NEU.raised(),
        borderRadius: 22,
        padding: "22px 26px",
        opacity,
        translate: `0px ${yOffset}px`,
        ...style,
      }}
    >
      {title && (
        <div
          style={{
            display: "flex",
            alignItems: "center",
            gap: 10,
            marginBottom: 14,
          }}
        >
          <span
            style={{
              width: 10,
              height: 10,
              borderRadius: "50%",
              backgroundColor: accentColor,
              boxShadow: `0 0 10px ${accentColor}`,
              display: "inline-block",
              flexShrink: 0,
            }}
          />
          <span
            style={{
              fontFamily: FONT_MONO,
              fontSize: 21,
              fontWeight: 700,
              color: accentColor,
              letterSpacing: 0.7,
              textTransform: "uppercase",
            }}
          >
            {title}
          </span>
        </div>
      )}
      {children}
    </div>
  );
};

export const SectionHeadline: React.FC<{
  readonly title: string;
  readonly subtitle?: string;
  readonly accentColor?: string;
  readonly delay?: number;
}> = ({ title, subtitle, accentColor = COLORS.cian, delay = 0 }) => {
  const frame = useCurrentFrame();
  const opacity = interpolate(frame, [delay, delay + 12], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const xOffset = interpolate(frame, [delay, delay + 15], [-20, 0], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

  return (
    <div
      style={{
        marginBottom: 20,
        opacity,
        translate: `${xOffset}px 0px`,
      }}
    >
      <div
        style={{
          fontSize: 54,
          fontWeight: 700,
          lineHeight: 1.08,
          color: COLORS.texto,
          letterSpacing: -0.8,
        }}
      >
        {title}
      </div>
      {subtitle && (
        <div
          style={{
            marginTop: 8,
            fontSize: 26,
            fontWeight: 600,
            color: accentColor,
            fontFamily: FONT_MONO,
          }}
        >
          {subtitle}
        </div>
      )}
    </div>
  );
};
