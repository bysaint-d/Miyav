import { Audio } from '@remotion/media';
import { Easing, Img, interpolate, Sequence, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';
import { Phone } from './Phone';
import { colors } from './ui';

const lines = [
  { text: 'Onlar da diqqətə, qayğıya və yeni dostlara ehtiyac duyurlar.', start: 0.1, end: 4.34 },
  { text: 'MIYAV — ev heyvanları üçün yeni dostluq dünyası.', start: 4.82, end: 8.02 },
  { text: 'Yaxınlığındakı insanları kəşf et, pişiyin üçün uyğun dostlar tap.', start: 8.44, end: 12.38 },
  { text: 'Heyvanının profilini yarat, imkanları araşdır və MIYAV ilə yeni əlaqələr qur.', start: 12.68, end: 17.78 },
  { text: 'Çünki hər dostluq bir toxunuşla başlaya bilər. MIYAV.', start: 18.14, end: 21.8 },
] as const;

type Voice = 'amalya' | 'arif';

const Still = ({ src, from, until }: { src: string; from: number; until: number }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const start = Math.round(from * fps);
  const end = Math.round(until * fps);
  const opacity = interpolate(frame, [start, start + 10, end - 10, end], [0, 1, 1, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const scale = interpolate(frame, [start, end], [1.04, 1.12], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });
  return (
    <Img
      src={staticFile(src)}
      style={{
        position: 'absolute',
        width: '100%',
        height: '100%',
        objectFit: 'cover',
        opacity,
        scale: String(scale),
      }}
    />
  );
};

export const CatFilm = ({ voice }: { voice: Voice }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const rate = voice === 'arif' ? 20.32 / 22 : 1;
  const spoken = lines.map((line) => ({
    text: line.text,
    start: line.start * rate,
    end: line.end * rate,
  }));
  const active = spoken.find((line) => frame >= line.start * fps && frame <= line.end * fps + 8);
  const appIn = interpolate(frame, [4.5 * fps, 5.1 * fps], [80, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });
  const endCard = interpolate(frame, [21.2 * fps, 21.8 * fps], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <div style={{ width: '100%', height: '100%', background: colors.background, overflow: 'hidden' }}>
      <Audio src={staticFile(voice === 'arif' ? 'audio/arif.mp3' : 'audio/amalya.mp3')} />
      <Audio src={staticFile('audio/score.mp3')} volume={frame < 22 * fps ? 0.16 : 0.34} />
      <Audio src={staticFile('audio/purr.mp3')} volume={0.2} durationInFrames={Math.round(4.4 * fps)} />
      <Audio
        src={staticFile('audio/purr.mp3')}
        from={Math.round(18 * fps)}
        volume={0.16}
        durationInFrames={Math.round(4 * fps)}
      />

      <Still src="cats/window.png" from={0} until={2.5} />
      <Still src="cats/eyes.png" from={2.3} until={4.7} />

      <div
        style={{
          position: 'absolute',
          inset: 0,
          background: colors.background,
          opacity: interpolate(frame, [4.4 * fps, 5 * fps, 17.7 * fps, 18.2 * fps], [0, 1, 1, 0], {
            extrapolateLeft: 'clamp',
            extrapolateRight: 'clamp',
          }),
        }}
      />

      <div
        style={{
          position: 'absolute',
          left: 90,
          top: 150,
          width: 780,
          opacity: interpolate(frame, [4.7 * fps, 5.3 * fps, 17.6 * fps, 18.2 * fps], [0, 1, 1, 0], {
            extrapolateLeft: 'clamp',
            extrapolateRight: 'clamp',
          }),
        }}
      >
        <div style={{ fontFamily: '"Segoe UI", sans-serif', color: colors.primary, fontSize: 28, letterSpacing: 3, fontWeight: 700 }}>
          MIYAV
        </div>
        <div style={{ marginTop: 16, fontFamily: '"Segoe UI", sans-serif', color: colors.ink, fontSize: 72, fontWeight: 700, lineHeight: 1.02 }}>
          Ev heyvanları üçün yeni dostluq dünyası.
        </div>
      </div>

      <Sequence from={Math.round(4.6 * fps)} durationInFrames={Math.round(3.7 * fps)} premountFor={fps}>
        <div style={{ position: 'absolute', right: 120, top: 80, translate: `0px ${appIn}px` }}>
          <Phone shots={['captures/cats-profile.png']} />
        </div>
      </Sequence>
      <Sequence from={Math.round(8.2 * fps)} durationInFrames={Math.round(4.4 * fps)} premountFor={fps}>
        <div
          style={{
            position: 'absolute',
            right: 80,
            top: 40,
            scale: String(
              interpolate(frame, [8.2 * fps, 12.4 * fps], [0.92, 1.08], {
                extrapolateLeft: 'clamp',
                extrapolateRight: 'clamp',
              }),
            ),
          }}
        >
          <Phone shots={['captures/map.png']} />
        </div>
      </Sequence>
      <Sequence from={Math.round(12.5 * fps)} durationInFrames={Math.round(5.6 * fps)} premountFor={fps}>
        <div style={{ position: 'absolute', right: 120, top: 80 }}>
          <Phone hold={80} shots={['captures/cats-profile.png', 'captures/adoption-detail.png']} />
        </div>
      </Sequence>

      <Still src="cats/play.png" from={18} until={21.6} />

      <div
        style={{
          position: 'absolute',
          inset: 0,
          background: colors.background,
          opacity: endCard,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          padding: '0 120px',
        }}
      >
        <div>
          <div style={{ fontFamily: '"Segoe UI", sans-serif', fontSize: 120, fontWeight: 700, color: colors.ink }}>
            miyav<span style={{ color: colors.primary }}>.</span>
          </div>
          <div style={{ marginTop: 12, fontFamily: '"Segoe UI", sans-serif', fontSize: 36, color: colors.muted }}>
            Hər dostluq bir toxunuşla başlaya bilər.
          </div>
        </div>
        <Phone shots={['captures/cats-profile.png']} />
      </div>

      {active ? (
        <div
          style={{
            position: 'absolute',
            left: frame > 4.6 * fps && frame < 18 * fps ? 70 : 310,
            bottom: 48,
            width: frame > 4.6 * fps && frame < 18 * fps ? 900 : 1300,
            textAlign: 'center',
            fontFamily: '"Segoe UI", sans-serif',
            fontSize: 40,
            lineHeight: 1.25,
            fontWeight: 600,
            color: colors.ink,
            background: 'rgba(247,245,239,0.92)',
            borderRadius: 18,
            padding: '16px 28px',
          }}
        >
          {active.text}
        </div>
      ) : null}
    </div>
  );
};

export const MiyavAd = () => <CatFilm voice="amalya" />;
export const MiyavAdMale = () => <CatFilm voice="arif" />;
