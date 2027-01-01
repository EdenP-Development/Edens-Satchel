# Satchel palette — ES-PLAYTEST-03C candidate

Status: implemented in the ES-PLAYTEST-03D candidate; compilation, actual rendering, and native acceptance pending. The populated emulator captures showed default violet primary container (active initiative row, selected die) and purple-gray default Material cards. Source inspection found `SatchelColors` in `android/app/src/main/kotlin/com/playereden/edensatchel/DiceTray.kt` overrides only primary, background, surface, surfaceVariant and outline roles. Unspecified Material scheme roles can therefore remain default violet. No new dependencies required.

## Role values

| Role | Hex |
|---|---|
| `primary` | `#D7BD8A` |
| `onPrimary` | `#24251E` |
| `primaryContainer` | `#635230` |
| `onPrimaryContainer` | `#FFF0CA` |
| `secondary` | `#B9C4A0` |
| `onSecondary` | `#25301F` |
| `secondaryContainer` | `#43513B` |
| `onSecondaryContainer` | `#E0E8CF` |
| `tertiary` | `#D6A77D` |
| `onTertiary` | `#362318` |
| `tertiaryContainer` | `#63422D` |
| `onTertiaryContainer` | `#FFE0C4` |
| `background` | `#24251E` |
| `onBackground` | `#E6D4AE` |
| `surface` | `#34382D` |
| `onSurface` | `#E6D4AE` |
| `surfaceVariant` | `#414034` |
| `onSurfaceVariant` | `#C6C3AE` |
| `surfaceDim` | `#24251E` |
| `surfaceBright` | `#4C5041` |
| `surfaceContainerLowest` | `#1B1D16` |
| `surfaceContainerLow` | `#2D3025` |
| `surfaceContainer` | `#34382D` |
| `surfaceContainerHigh` | `#3C4033` |
| `surfaceContainerHighest` | `#484B3D` |
| `outline` | `#9B906E` |
| `outlineVariant` | `#6D705C` |
| `inverseSurface` | `#E6D4AE` |
| `inverseOnSurface` | `#292C22` |
| `inversePrimary` | `#67532D` |
| `error` | `#F3B5A7` |
| `onError` | `#4C1F19` |
| `errorContainer` | `#71372D` |
| `onErrorContainer` | `#FFE1D9` |
| `surfaceTint` | `#D7BD8A` (primary) |
| `scrim` | `#000000` |

## Calculated opaque color-pair contrast

Relative luminance using linearized sRGB and `(Llighter + 0.05)/(Ldarker + 0.05)`. These are computed design values only, not accessibility certification or rendered-pixel proof. Target ≥4.5:1 for normal text. Disabled controls, scrims, transparency, art overlay, focus/selection and real displays require separate review.

| Foreground role | Background role | Ratio |
|---|---|---:|
| onPrimary | primary | 8.49:1 |
| onPrimaryContainer | primaryContainer | 6.68:1 |
| onSecondary | secondary | 7.54:1 |
| onSecondaryContainer | secondaryContainer | 6.70:1 |
| onTertiary | tertiary | 6.87:1 |
| onTertiaryContainer | tertiaryContainer | 7.12:1 |
| onBackground | background | 10.60:1 |
| onSurface | surface | 8.23:1 |
| onSurfaceVariant | surfaceVariant | 5.89:1 |
| onSurface | surfaceDim | 10.60:1 |
| onSurface | surfaceBright | 5.69:1 |
| onSurface | surfaceContainerLowest | 11.66:1 |
| onSurface | surfaceContainerLow | 9.22:1 |
| onSurface | surfaceContainer | 8.23:1 |
| onSurface | surfaceContainerHigh | 7.29:1 |
| onSurface | surfaceContainerHighest | 6.13:1 |
| inverseOnSurface | inverseSurface | 9.74:1 |
| inversePrimary | inverseSurface | 5.05:1 |
| onError | error | 7.89:1 |
| onErrorContainer | errorContainer | 7.45:1 |
| primary | background | 8.49:1 |
| primary | surfaceContainerHighest | 4.91:1 |
| outline | background | 4.86:1 |

## Integration and acceptance

Update the single shared `darkColorScheme` with these explicit primary, secondary, tertiary, error, inverse and surface roles. Preserve existing primary/background/surface text colors, all component tags and semantic state. Active turn remains explicitly labeled; inspect highlight color against neutral cards. Do not rely on color alone. Retain native disabled states. Verify selected dice, active encounter, normal cards, dialogs, form text, switches, portrait/tablet and large text in actual emulator screenshots; compare exact artifacts from before and after. Test existing behavior and ensure startup light artwork independent. No visual acceptance until actual captures inspected.
