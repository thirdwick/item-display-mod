# Item Display

Client-side Minecraft 1.8.9 Forge mod for tracking items as independently
draggable OneConfig HUD elements.

## Requirements

- Minecraft 1.8.9 with Forge `11.15.1.2318`
- OneConfig for Forge 1.8.9
- Java 8-compatible mod runtime

## Use

- Open the mod's OneConfig settings or run `/itemhud`. All display management
  and appearance controls are native options in the OneConfig menu; there are
  no separate custom screens. `/itemhud table` is retained as an alias.
- Click a row in **Tracked displays** to load it into the **Selected Display**
  controls. Enter any item registry ID (for example
  `minecraft:golden_apple`) and metadata to add a display, or use **Capture
  held item**.
- Each tracked display is its own draggable HUD element. Open OneConfig's HUD
  editor to move items independently; their positions are saved with the item
  settings. Select a row to edit its style, full-element scale, background,
  count color, low-stock warning, and show-at-zero option. Those settings save
  immediately; item ID and metadata changes use **Save changes**.
- The HUD Settings category controls global enablement, inventory count
  options, count format, and whether to hide HUD elements in other menus.
- Settings are saved in `.minecraft/config/itemdisplay-items.json`. Existing
  grouped item data is migrated to individual displays on first load.
- Run `/itemhud capture` to add the held item directly to the display list.

## Build

Run `gradlew.bat build` on Windows or `./gradlew build` on Linux/macOS with
JDK 17 or newer available to Gradle. The mod is compiled for Java 8 (class
version 52). The remapped distributable jar is written to `build/libs/` with
the `-all` suffix.
