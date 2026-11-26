import React from "react";
import { TransitionSeries, linearTiming } from "@remotion/transitions";
import { fade } from "@remotion/transitions/fade";
import { slide } from "@remotion/transitions/slide";
import { wipe } from "@remotion/transitions/wipe";
import { Scene01Intro } from "./scenes/Scene01Intro";
import { Scene02Architecture } from "./scenes/Scene02Architecture";
import { Scene03ThermostatTitle } from "./scenes/Scene03ThermostatTitle";
import { Scene04ThermostatLogic } from "./scenes/Scene04ThermostatLogic";
import { Scene05ThermostatGui } from "./scenes/Scene05ThermostatGui";
import { Scene06GridTitle } from "./scenes/Scene06GridTitle";
import { Scene07GridLogic } from "./scenes/Scene07GridLogic";
import { Scene08GridGui } from "./scenes/Scene08GridGui";
import { Scene09ChallengesOutro } from "./scenes/Scene09ChallengesOutro";

// 9 escenas: 300 + 1080 + 150 + 1020 + 1080 + 150 + 1440 + 1740 + 510 = 7470 frames
// 8 transiciones de 15 frames = 120 frames solapados
// Duración total exacta = 7470 - 120 = 7350 frames (245 s = 4:05 a 30 fps)
export const DBAPractica2Video: React.FC = () => {
  return (
    <TransitionSeries>
      <TransitionSeries.Sequence name="01 Intro" durationInFrames={300}>
        <Scene01Intro />
      </TransitionSeries.Sequence>
      <TransitionSeries.Transition
        presentation={wipe({ direction: "from-left" })}
        timing={linearTiming({ durationInFrames: 15 })}
      />

      <TransitionSeries.Sequence name="02 Arquitectura y Ciclo" durationInFrames={1080}>
        <Scene02Architecture />
      </TransitionSeries.Sequence>
      <TransitionSeries.Transition
        presentation={slide({ direction: "from-right" })}
        timing={linearTiming({ durationInFrames: 15 })}
      />

      <TransitionSeries.Sequence name="03 Termostato Intro" durationInFrames={150}>
        <Scene03ThermostatTitle />
      </TransitionSeries.Sequence>
      <TransitionSeries.Transition
        presentation={fade()}
        timing={linearTiming({ durationInFrames: 15 })}
      />

      <TransitionSeries.Sequence name="04 Termostato Lógica" durationInFrames={1020}>
        <Scene04ThermostatLogic />
      </TransitionSeries.Sequence>
      <TransitionSeries.Transition
        presentation={slide({ direction: "from-right" })}
        timing={linearTiming({ durationInFrames: 15 })}
      />

      <TransitionSeries.Sequence name="05 Termostato GUI" durationInFrames={1080}>
        <Scene05ThermostatGui />
      </TransitionSeries.Sequence>
      <TransitionSeries.Transition
        presentation={wipe({ direction: "from-left" })}
        timing={linearTiming({ durationInFrames: 15 })}
      />

      <TransitionSeries.Sequence name="06 Grid Intro" durationInFrames={150}>
        <Scene06GridTitle />
      </TransitionSeries.Sequence>
      <TransitionSeries.Transition
        presentation={fade()}
        timing={linearTiming({ durationInFrames: 15 })}
      />

      <TransitionSeries.Sequence name="07 Grid Lógica" durationInFrames={1440}>
        <Scene07GridLogic />
      </TransitionSeries.Sequence>
      <TransitionSeries.Transition
        presentation={slide({ direction: "from-right" })}
        timing={linearTiming({ durationInFrames: 15 })}
      />

      <TransitionSeries.Sequence name="08 Grid GUI" durationInFrames={1740}>
        <Scene08GridGui />
      </TransitionSeries.Sequence>
      <TransitionSeries.Transition
        presentation={fade()}
        timing={linearTiming({ durationInFrames: 15 })}
      />

      <TransitionSeries.Sequence name="09 Retos y Cierre" durationInFrames={510}>
        <Scene09ChallengesOutro />
      </TransitionSeries.Sequence>
    </TransitionSeries>
  );
};
