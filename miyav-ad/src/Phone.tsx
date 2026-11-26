import { Easing, Img, interpolate, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';

type PhoneProps = {
  readonly shots: readonly string[];
  readonly hold?: number;
};

export const Phone = ({ shots, hold = 48 }: PhoneProps) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const rise = interpolate(frame, [0, Math.round(0.7 * fps)], [56, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.bezier(0.16, 1, 0.3, 1),
  });
  const fade = interpolate(frame, [0, 10], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const slide = 14;
  const last = shots.length - 1;
  const segment = Math.min(Math.max(last - 1, 0), Math.floor(frame / hold));
  const local = frame - segment * hold;
  const travel =
    last === 0 || frame >= last * hold
      ? 0
      : interpolate(local, [hold - slide, hold], [0, 1], {
          extrapolateLeft: 'clamp',
          extrapolateRight: 'clamp',
          easing: Easing.bezier(0.16, 1, 0.3, 1),
        });
  const position = frame >= last * hold ? last : segment + travel;

  return (
    <div
      style={{
        width: 430,
        height: 880,
        opacity: fade,
        translate: `0px ${rise}px`,
        position: 'relative',
      }}
    >
      <div
        style={{
          position: 'absolute',
          inset: 0,
          borderRadius: 58,
          background: '#17241F',
          boxShadow: '0 30px 70px rgba(38, 60, 53, 0.22)',
        }}
      />
      <div
        style={{
          position: 'absolute',
          top: 14,
          left: 14,
          right: 14,
          bottom: 14,
          borderRadius: 46,
          overflow: 'hidden',
          background: '#F7F5EF',
        }}
      >
        {shots.map((shot, index) => (
          <Img
            key={shot}
            src={staticFile(shot)}
            style={{
              position: 'absolute',
              width: '100%',
              height: '100%',
              objectFit: 'cover',
              translate: `0% ${(index - position) * 100}%`,
            }}
          />
        ))}
      </div>
    </div>
  );
};
