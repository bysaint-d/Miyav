import { Copy, Frame } from '../ui';
import { Phone } from '../Phone';

export const HomeScene = () => {
  return (
    <Frame>
      <Copy
        eyebrow="Ana səhifə"
        title="Dostuna nə lazımdır?"
        body="İt gəzdirmə, evdə baxım, müvəqqəti qalma və evə ziyarət."
      />
      <Phone
        hold={50}
        shots={['captures/home.png', 'captures/home-services.png', 'captures/home-nearby.png']}
      />
    </Frame>
  );
};
