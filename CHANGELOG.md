# Changelog — Hub Bulk Updater

All notable user-facing changes to **Hub Bulk Updater** (`rcHubBulkUpdater`) are documented in this file.

## [1.1.1] - 2026-12-30

### Changed
- **Preserve Active Field View Mode on Filter Reset**: Clicking **Reset** in the Device Matrix header now clears search and column filters while keeping the currently selected **Field View** (`Attributes Only`, `Both Attributes & Preferences`, `Driver Preferences Only`, or `Rooms, Default State & Commands`).

### Fixed
- **Reliable `Default Current State` Persistence (Including Hub Mesh Linked Devices)**: Switched `Default Current State` bulk updates and Undo restores to Hubitat UI2's dedicated `/device/setDefaultCurrentState` endpoint (working across both local devices and Hub Mesh `linked` child devices without triggering driver `updated()`), added live `/device/fullJson` post-save read-back verification for both Room and Default Current State updates, logged per-device metadata failures to Hubitat Logs, and preserved `defaultCurrentState` and `showOnHome` flags when saving Driver Preferences.

## [1.1.0] - 2026-12-29

### Added
- **Dynamic Per-Model / Per-Device Driver Preference Discovery**: Introspects driver preferences per hardware/firmware variant (`driver + manufacturer/model/deviceType/firmware`) and per device on dynamic conditional Groovy drivers (such as multi-model Zooz and Inovelli drivers) so each row only exposes preferences actually supported by that physical device.
- **Hardware-Safe Semantic Grouping for Generic `configParam##` Settings**: Automatically groups generic numbered preference keys (`configParam##`, `param##`, etc.) by normalized human-readable title and compatible value domain (`enum` option value map or numeric range) while writing back to each device's native `configParam##` key on save—preventing unrelated settings on different models from colliding under the same parameter number and allowing matching settings across models to bulk-edit together safely.
- **Bulk `Default Current State` Editing, Filtering & Undo Rollback**: Expanded **Rooms & Commands (All Devices)** into **Rooms, Default State & Commands** with a sortable/filterable **Default State** column (including **No Default State** and **Has Value** filters), click-to-copy cell values, per-device supported-attribute validation in **Review & Bulk Update**, combined single-POST Room + Default State saving (preserving `showOnHome`), and full 1-click **Undo History** restoration.

## [1.0.3] - 2026-12-28

### Changed
- Streamlined **Device Matrix** column headers and filter pills (**No Room** and **Has Value**) with adaptive minimum column widths so sticky titles, sort chevrons, summary badges, and dropdown labels fit cleanly on a single line across desktop and `1280px` laptop viewports.
- Updated the 3-column summary KPI grid (`lg:col-4`) and PrimeVue dropdown triggers to prevent pill squeezing or ellipsis clipping on narrower screens.

### Fixed
- Added a per-driver custom-setter schema cap during driver introspection and ensured multi-device batch completion log counts reflect final-step response status accurately.

## [1.0.2] - 2026-12-27

### Added
- **`Rooms & Commands (All Devices)` Matrix View**: Added a fourth **Field View** mode that brings every device on your hub—including notification-only child devices, sensors, button controllers, and virtual status devices with zero editable attributes or driver preferences—into a clean `[Device | Room | Driver]` matrix for bulk Room assignment, click-to-copy Room values, and bulk Custom Commands.
- **Explicit `Unassigned (No Room)` Room Filter**: Added `Unassigned (No Room)` directly to the **Room** column header filter dropdown so you can isolate every device missing a Hubitat Room assignment in one click.
- **1-Click Cross-View Filter Hints**: Searching or filtering by Driver, Room, Capability, Category, or Protocol in Attribute/Preference views now detects matching devices outside the active view and offers a 1-click button to reveal them in **Rooms & Commands (All Devices)** instead of showing an empty dead end.

### Changed
- **Sensor, Button & Notification Devices Sub-Accordion**: Renamed **Read-Only Devices** to **Sensor, Button & Notification Devices** (`Room & Command capable`) with a 1-click **Open in Matrix** button, improved per-step error logging, and removed unused legacy helpers.

## [1.0.1] - 2026-12-17

### Changed
- **Configuration Accordion Summary Badges & UI2 Polish**: Upgraded Configuration sections into collapsible Hubitat UI2 accordions with live-updating `.rc-meta-pill` summary badges, unified primary-blue UI2 back navigation, aligned PrimeVue modal switch and metadata pill styling, hardened `X-Editor-Key` / JSON BOM handling, and added multi-page `docs/` user guides with screenshots.

## [1.0.0] - 2026-12-15

### Added
- **Side-by-Side Device, Room & Driver Preference Matrix**: View, compare, filter, and sort Hubitat **Room** assignments and editable device states (`switch`, `level`, `colorTemperature`, `hue`, `saturation`, `thermostatSetpoint`, `position`, and custom writable attributes) alongside built-in and custom **Driver Preferences** across your entire hub in one native Hubitat UI2 table (sorted `A–Z, æ, ø, å` by default).
- **Automatic All-Device & Driver Discovery**: Automatically authorizes hub devices and discovers built-in and custom driver preferences, human-readable labels, `enum` dropdown choices, numeric range bounds, and custom attribute setter commands with zero manual setup.
- **Battery vs. Mains Power Indicators & Filters**: Inline power-source icons before every device name (mains plug vs. battery level with `%` tooltip and `<= 20%` low-battery highlight) plus **Battery Powered** and **Mains Powered** category filters.
- **1-Click Copy, Hardware Preference Sync, Range Validation & Smart Diff Skip**: Click any device, driver, room, or value cell to copy settings into the sticky bottom update row with live numeric range validation; **Review & Bulk Update** previews every planned change, saves driver preferences through Hubitat's hardware `updated()` lifecycle (including 2-stage dynamic preferences), automatically skips devices that already match, and paces updates safely one device at a time with live inline progress.
- **Bulk Command Runner, Hardware Polling & 1-Click Undo**: Run any capability or custom driver command across checked devices, trigger paced over-the-air `refresh()` hardware polling when needed, and roll back device states, rooms, and preferences in one click from **Undo History**.
