import type { ReactNode } from 'react';
import { Easing, interpolate, useCurrentFrame, useVideoConfig } from 'remotion';

export const colors = {
  background: '#F7F5EF',
  ink: '#263C35',
  muted: '#67706A',
  primary: '#315B49',
  peach: '#FBE7D9',
  mint: '#DCEEE5',
  white: '#FFFFFF',
};

type CopyProps = {
  readonly eyebrow: string;
  readonly title: string;
  readonly body: string;
};

export const Copy = ({ eyebrow, title, body }: CopyProps) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const rise = interpolate(frame, [0, Math.round(0.6 * fps)], [28, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });
  const opacity = interpolate(frame, [0, 12], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <div style={{ width: 760, opacity, translate: `0px ${rise}px` }}>
      <div
        style={{
          fontFamily: '"Segoe UI", sans-serif',
          fontSize: 28,
          letterSpacing: 4,
          fontWeight: 700,
          color: colors.primary,
          textTransform: 'uppercase',
        }}
      >
        {eyebrow}
      </div>
      <div
        style={{
          marginTop: 18,
          fontFamily: '"Segoe UI", sans-serif',
          fontSize: 84,
          lineHeight: 0.98,
          fontWeight: 700,
          color: colors.ink,
          letterSpacing: -1.5,
        }}
      >
        {title}
      </div>
      <div
        style={{
          marginTop: 28,
          fontFamily: '"Segoe UI", sans-serif',
          fontSize: 40,
          lineHeight: 1.25,
          color: colors.muted,
          maxWidth: 680,
        }}
      >
        {body}
      </div>
    </div>
  );
};

export const Frame = ({ children }: { readonly children: ReactNode }) => {
  return (
    <div
      style={{
        width: '100%',
        height: '100%',
        background: colors.background,
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        padding: '0 110px 0 120px',
        position: 'relative',
        overflow: 'hidden',
      }}
    >
      <div
        style={{
          position: 'absolute',
          width: 720,
          height: 720,
          borderRadius: 720,
          background: colors.peach,
          right: 80,
          top: 180,
        }}
      />
      {children}
    </div>
  );
};
