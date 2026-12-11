# DESIGN: NatorMail

## Style Direction
Calm, crisp privacy-utility aesthetic: deep Pine Teal primary paired with warm slate tonal surfaces and Copper Amber accents dedicated strictly to 10-minute TTL badges and extracted OTP codes.

## Anti-Slop Commitments
- Flat tonal surface hierarchy (`surfaceContainerLowest` to `surfaceContainerHighest`); zero purple/indigo gradients, zero nested cards.
- Max one primary CTA per screen.
- Strict 4/8dp spacing grid; minimum 48dp × 48dp touch targets.

## Color Roles (Light / Dark — Verified ≥ 6.0:1 WCAG AA)
| Role | Light Hex | Dark Hex | Usage |
| :--- | :--- | :--- | :--- |
| primary | `#006A5E` | `#52DBC9` | Main CTA, active watch pulse, selected toggles |
| onPrimary | `#FFFFFF` | `#003730` | Content on primary |
| primaryContainer | `#9EF2E2` | `#005047` | Active address hero card, active nav pill |
| onPrimaryContainer | `#00201C` | `#9EF2E2` | Content on primaryContainer |
| secondary | `#4A635E` | `#B1CCC6` | Supporting accents |
| onSecondary | `#FFFFFF` | `#1C3530` | Content on secondary |
| secondaryContainer | `#CCE8E2` | `#334B47` | Tonal secondary buttons, selected filter chips |
| onSecondaryContainer | `#06201B` | `#CCE8E2` | Content on secondaryContainer |
| tertiary | `#8C4F00` | `#FFB870` | 10-minute warnings & OTP highlights |
| onTertiary | `#FFFFFF` | `#4B2800` | Content on tertiary |
| tertiaryContainer | `#FFDCBE` | `#6B3B00` | OTP hero banner, Offline banner, TTL pill |
| onTertiaryContainer | `#2D1600` | `#FFDCBE` | Content on tertiaryContainer |
| background | `#F4F8F6` | `#0E1514` | App canvas |
| onBackground | `#161D1C` | `#DCE4E2` | Primary body copy |
| surface | `#F4F8F6` | `#0E1514` | Top bar and base surface |
| onSurface | `#161D1C` | `#DCE4E2` | Headings and list titles |
| surfaceVariant | `#DAE5E1` | `#3F4946` | Muted dividers |
| onSurfaceVariant | `#3F4946` | `#BEC9C5` | Captions and timestamps |
| surfaceContainerLowest | `#FFFFFF` | `#090F0E` | Message rows, clean text body |
| surfaceContainerLow | `#EEF3F1` | `#161D1C` | Bottom nav bar, Live Watch bar |
| surfaceContainer | `#E8EEEC` | `#1A2120` | Settings & metadata panels |
| surfaceContainerHigh | `#E2E8E6` | `#242B2A` | Elevated containers |
| surfaceContainerHighest | `#DCE3E0` | `#2F3635` | Locked badges, inactive switches |
| outline | `#6F7976` | `#899390` | Input borders, switch tracks |
| outlineVariant | `#BEC9C5` | `#3F4946` | 1dp flat row borders |
| error | `#BA1A1A` | `#FFB4AB` | Validation & destructive icons |
| onError | `#FFFFFF` | `#690005` | Content on error |
| errorContainer | `#FFDAD6` | `#93000A` | Error badge & destructive fills |
| onErrorContainer | `#410002` | `#FFDAD6` | Content on errorContainer |
