import { Copy, Frame } from '../ui';
import { Phone } from '../Phone';

export const Opening = () => {
  return (
    <Frame>
      <Copy
        eyebrow="miyav."
        title="Balaca dostuna böyük qayğı."
        body="Sən rahat ol, balaca dostun etibarlı əllərdə olsun."
      />
      <Phone shots={['captures/home.png']} />
    </Frame>
  );
};
