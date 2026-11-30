# MIYAV design system

Android, JavaFX Desktop, and Web use one orange-and-white brand palette. Resource and CSS identifiers may retain legacy names for compatibility, but their values must follow these tokens.

| Token | Value | Use |
| --- | --- | --- |
| Primary orange | `#F58227` | Main actions, selected navigation, brand marks and charts |
| White | `#FFFFFF` | Main page and card surfaces |
| Light orange | `#FFF3E8` | Selected chips, secondary cards and highlighted states |
| Primary text | `#26352F` | Headings and body copy |
| Secondary text | `#737373` | Captions, hints and metadata |
| Neutral | `#F2F2F2` | Borders, dividers, muted surfaces and skeletons |
| Deep orange | `#A84A08` | Hover and pressed states |

Use primary text on orange controls for readable contrast. Use orange as an accent rather than a full-page fill. Success, warning, and error states keep distinct semantic colors.

## Token locations

- Android: `android-app/src/main/res/values/colors.xml`, consumed by `themes.xml` and layouts. `values-night/colors.xml` keeps the same requested white appearance when Android is in dark system mode.
- JavaFX: `desktop-app/src/main/resources/az/miyav/desktop/miyav.css`; components use the `.root` token variables.
- Web: `website/app/globals.css`; Tailwind color aliases resolve through the root tokens.

## Shape and spacing

- Controls: 14 dp/px corner radius; cards: 20–22; sheets: 26–28; pills for chips and badges.
- Spacing scale: 4, 8, 12, 16, 20, 24, 32.
- Cards use one subtle shadow or a neutral border. Avoid both heavy shadows and decorative gradients together.
- Navigation icons share a 24 dp base size on Android and consistent visual weight on desktop/web.

## Interaction states

- Primary action: orange with graphite text; hover/pressed: deep orange.
- Selected filter/navigation: light orange surface with orange icon or label.
- Loading: neutral skeletons; empty states: concise explanation and an available next action.
- Data-dependent business details, ratings, hours, and prices display only when supplied by the existing backend.
