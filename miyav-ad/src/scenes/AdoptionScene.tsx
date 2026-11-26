import { Copy, Frame } from '../ui';
import { Phone } from '../Phone';

export const AdoptionScene = () => {
  return (
    <Frame>
      <Copy
        eyebrow="Sahibləndirmə"
        title="Bir ev, bir ömürlük dostluq."
        body="Elanlar, şəkillər və sahiblə birbaşa əlaqə."
      />
      <Phone
        hold={58}
        shots={[
          'captures/adoption.png',
          'captures/adoption-list.png',
          'captures/adoption-detail.png',
        ]}
      />
    </Frame>
  );
};
