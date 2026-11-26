import { loadFont as loadSpaceGrotesk } from "@remotion/google-fonts/SpaceGrotesk";
import { loadFont as loadJetBrainsMono } from "@remotion/google-fonts/JetBrainsMono";
import type React from "react";

const spaceGrotesk = loadSpaceGrotesk("normal", {
  weights: ["400", "600", "700"],
  subsets: ["latin"],
});

const jetBrainsMono = loadJetBrainsMono("normal", {
  weights: ["400", "600", "700"],
  subsets: ["latin"],
});

export const FONT_SANS = spaceGrotesk.fontFamily;
export const FONT_MONO = jetBrainsMono.fontFamily;

export const COLORS = {
  // Base Neumorphism Retro-Arcade
  fondoOscuro: "#1A1D2E", // Superficie base para sombras claras + oscuras
  panel: "#202438",       // Superficie elevada (raised)
  panelClaro: "#262B42",  // Superficie activa / resaltada
  inset: "#131624",       // Superficie hundida (pressed/well)
  borde: "rgba(255, 255, 255, 0.07)",

  // Colores oficiales de VisorTermostato y VisorGrid (fieles a Swing)
  fondo: "#0F172A",
  escalaLibre: "#475569",
  margenVisitada: "#256387",
  limiteMuro: "#945F53",

  // Acentos Retro-Arcade interesantes
  cian: "#4CC9F0",        // Arcade Ice Cyan
  verde: "#38F2AF",       // Phosphor Mint
  purpura: "#A87FF3",     // Synth Violet
  ambar: "#FFB74D",       // Warm Tangerine
  rojo: "#FF5E7E",        // Hot Coral
  texto: "#F1F5F9",       // Warm Cream
  textoSuave: "#9CA8C7",  // Lavender Slate
} as const;

export const NEU = {
  raised: (accent?: string): React.CSSProperties => ({
    backgroundColor: COLORS.panel,
    border: accent ? `1.5px solid ${accent}` : `1px solid ${COLORS.borde}`,
    boxShadow:
      "-8px -8px 18px rgba(48, 55, 88, 0.55), 10px 10px 22px rgba(7, 9, 17, 0.88)",
  }),
  raisedActive: (accent: string): React.CSSProperties => ({
    backgroundColor: COLORS.panelClaro,
    border: `2px solid ${accent}`,
    boxShadow: `-8px -8px 18px rgba(52, 60, 96, 0.6), 10px 10px 24px rgba(7, 9, 17, 0.92), 0 0 24px ${accent}33`,
  }),
  inset: (borderColor?: string): React.CSSProperties => ({
    backgroundColor: COLORS.inset,
    border: `1px solid ${borderColor ?? "rgba(255, 255, 255, 0.04)"}`,
    boxShadow:
      "inset 5px 5px 12px rgba(6, 8, 15, 0.9), inset -4px -4px 10px rgba(48, 55, 88, 0.4)",
  }),
} as const;
