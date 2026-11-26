import { Copy, Frame } from '../ui';
import { Phone } from '../Phone';

export const NearScene = () => {
  return (
    <Frame>
      <Copy
        eyebrow="Yaxınlığında"
        title="Yaxınındakı qayğı."
        body="Təxmini xidmət əraziləri. Şəxsi ünvanlar göstərilmir."
      />
      <Phone shots={['captures/map.png']} />
    </Frame>
  );
};
