import { Composition } from 'remotion';
import { MiyavAd, MiyavAdMale } from './MiyavAd';

export const RemotionRoot = () => {
  return (
    <>
      <Composition
        id="MiyavAd"
        component={MiyavAd}
        durationInFrames={720}
        fps={30}
        width={1920}
        height={1080}
      />
      <Composition
        id="MiyavAdMale"
        component={MiyavAdMale}
        durationInFrames={660}
        fps={30}
        width={1920}
        height={1080}
      />
    </>
  );
};
