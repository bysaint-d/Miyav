import { Copy, Frame } from '../ui';
import { Phone } from '../Phone';

export const SearchScene = () => {
  return (
    <Frame>
      <Copy
        eyebrow="Axtarış"
        title="Qayğı tap."
        body="Dostun üçün doğru insanı seç. Bakı, Sumqayıt və Abşeron."
      />
      <Phone hold={62} shots={['captures/search.png', 'captures/search-walking.png']} />
    </Frame>
  );
};
