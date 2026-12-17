# Changelog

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
