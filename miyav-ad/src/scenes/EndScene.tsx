import { Easing, interpolate, useCurrentFrame, useVideoConfig } from 'remotion';
import { colors } from '../ui';

export const EndScene = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const opacity = interpolate(frame, [0, 14], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const rise = interpolate(frame, [0, Math.round(0.7 * fps)], [24, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });

  return (
    <div
      style={{
        width: '100%',
        height: '100%',
        background: colors.background,
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        opacity,
        translate: `0px ${rise}px`,
      }}
    >
      <div
        style={{
          fontFamily: '"Segoe UI", sans-serif',
          fontSize: 140,
          fontWeight: 700,
          letterSpacing: 2,
          color: colors.ink,
        }}
      >
        miyav<span style={{ color: colors.primary }}>.</span>
      </div>
      <div
        style={{
          marginTop: 28,
          fontFamily: '"Segoe UI", sans-serif',
          fontSize: 44,
          color: colors.muted,
        }}
      >
        Öz hesabın. Heyvanların. Bütün qayğı bir yerdə.
      </div>
      <div
        style={{
          marginTop: 22,
          fontFamily: '"Segoe UI", sans-serif',
          fontSize: 32,
          color: colors.primary,
        }}
      >
        Bakı · Sumqayıt · Abşeron
      </div>
    </div>
  );
};
