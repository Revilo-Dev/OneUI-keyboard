# OneUI Keyboard implementation plan

| Phase | Work |
| --- | --- |
| Foundation | Audited FUTO, both distribution variants, and the linked toolkit's gallery and licenses. The first build required the installed Python, Windows trust store, and SDK AAPT2. |
| Keyboard appearance | Implemented One UI palettes, keycap styling, compact spacing, and a refreshed suggestion strip. |
| Themes | Added a live color theme editor and new optional FUTO archive fields. Existing photo and custom themes remain supported. |
| Settings | Added a collapsible settings home and seven categories. Linked compatible toolkit widgets and kept the existing preference routes and storage. |
| Toolbar and layout | Added visibility and reset using the existing action registry and reorderable shortcut editor. Kept the existing keyboard sizing controls. |
| Polish | Confirmed layout definitions, diacritics, and the source of an importable dictionary. See `TESTING.md` for functional coverage. |
| Verification | See `TESTING.md` for the built APK, emulator checks, and open coverage. |
