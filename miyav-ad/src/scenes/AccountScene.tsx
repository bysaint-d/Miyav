import { Copy, Frame } from '../ui';
import { Phone } from '../Phone';

export const AccountScene = () => {
  return (
    <Frame>
      <Copy
        eyebrow="Hesab"
        title="Qayğı bir addımlıqda."
        body="Qonaq kimi bax. Sifariş, heyvan profili və xəritə üçün daxil ol."
      />
      <Phone hold={46} shots={['captures/profile.png', 'captures/bookings.png', 'captures/auth.png']} />
    </Frame>
  );
};
