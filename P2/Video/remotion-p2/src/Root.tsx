import React from "react";
import { Composition, Folder } from "remotion";
import { DBAPractica2Video } from "./DBAPractica2Video";
import { Scene01Intro } from "./scenes/Scene01Intro";
import { Scene02Architecture } from "./scenes/Scene02Architecture";
import { Scene03ThermostatTitle } from "./scenes/Scene03ThermostatTitle";
import { Scene04ThermostatLogic } from "./scenes/Scene04ThermostatLogic";
import { Scene05ThermostatGui } from "./scenes/Scene05ThermostatGui";
import { Scene06GridTitle } from "./scenes/Scene06GridTitle";
import { Scene07GridLogic } from "./scenes/Scene07GridLogic";
import { Scene08GridGui } from "./scenes/Scene08GridGui";
import { Scene09ChallengesOutro } from "./scenes/Scene09ChallengesOutro";

export const RemotionRoot: React.FC = () => {
  return (
    <>
      <Composition
        id="DBAPractica2"
        component={DBAPractica2Video}
        width={1920}
        height={1080}
        fps={30}
        durationInFrames={7350}
      />

      <Folder name="Escenas">
        <Composition
          id="Scene01Intro"
          component={Scene01Intro}
          width={1920}
          height={1080}
          fps={30}
          durationInFrames={300}
        />
        <Composition
          id="Scene02Architecture"
          component={Scene02Architecture}
          width={1920}
          height={1080}
          fps={30}
          durationInFrames={1080}
        />
        <Composition
          id="Scene03ThermostatTitle"
          component={Scene03ThermostatTitle}
          width={1920}
          height={1080}
          fps={30}
          durationInFrames={150}
        />
        <Composition
          id="Scene04ThermostatLogic"
          component={Scene04ThermostatLogic}
          width={1920}
          height={1080}
          fps={30}
          durationInFrames={1020}
        />
        <Composition
          id="Scene05ThermostatGui"
          component={Scene05ThermostatGui}
          width={1920}
          height={1080}
          fps={30}
          durationInFrames={1080}
        />
        <Composition
          id="Scene06GridTitle"
          component={Scene06GridTitle}
          width={1920}
          height={1080}
          fps={30}
          durationInFrames={150}
        />
        <Composition
          id="Scene07GridLogic"
          component={Scene07GridLogic}
          width={1920}
          height={1080}
          fps={30}
          durationInFrames={1440}
        />
        <Composition
          id="Scene08GridGui"
          component={Scene08GridGui}
          width={1920}
          height={1080}
          fps={30}
          durationInFrames={1740}
        />
        <Composition
          id="Scene09ChallengesOutro"
          component={Scene09ChallengesOutro}
          width={1920}
          height={1080}
          fps={30}
          durationInFrames={510}
        />
      </Folder>
    </>
  );
};
