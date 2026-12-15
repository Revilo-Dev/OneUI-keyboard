# Keyboard architecture

`LatinIME` is the Android input method service. The keyboard uses layout definitions in `java/assets/layouts`, resolves the active subtype and input-context variants in `v2keyboard`, and draws keys through the existing `KeyboardView` and `MainKeyboardView`. `UixManager` hosts the keyboard alongside the Compose suggestion strip and action panels.

`SettingsActivity` and `SettingsNavigator` host setup, search, and the existing preference screens. The UI uses both DataStore and the legacy SharedPreferences. Existing routes are entry points from the IME and from other screens.

`KeyboardColorScheme`, `BasicThemeProvider`, and `AdvancedThemeMatcher` supply renderer and Compose colors and key styling. `ZipThemes` manages custom theme archives. `KeyboardLayoutPreview` renders a real keyboard model with a theme provider.

The input logic, dictionary facilitator, spell checker, native dictionary library, and local language models supply typing suggestions independently of the settings UI. FUTO's swipe and voice integrations use the existing native libraries and model assets.

The adjacent OneUI9 Toolkit checkout at `5d4827260c17177e609616e3f99d9697fc1ebf7e` includes a Views-based library and a separate gallery. Its settings examples use `ToolbarLayout`, palette-aware preference grouping, sliders, and search. The keyboard's minimum API is 24. The toolkit's minimum is 23 and its library compiles against API 36.

## Integration

The `oneui-toolkit` Gradle module links `ActionCardView`, `OneUISlider`, and their resources directly from the checkout. Its palette adapter connects them to the settings activity's Android theme. The complete toolkit also depends on SESL AppCompat and Material, which share class names with the dependencies FUTO uses. The adapter keeps those overlapping dependencies out of the APK. The settings navigation and search continue to use the existing Compose screens under a shared settings palette.

`OneUiKeyAppearance` extends FUTO's advanced theme options and JSON format. Imported values are bounded before use. Key dimensions are calculated by the existing layout engine. Illustrations and decorative resources from the toolkit gallery are excluded from the build.

The app keeps the existing application ID and launcher activity and IME entry points. This preserves the data namespace for existing installations that use the same signing key.
