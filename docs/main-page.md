[← Back to Overview](../README.md) · **Main Dashboard** · [Configuration & Mesh Safety](configuration.md)

---

# Device Matrix, Bulk Updates, Commands & Undo History — Hub Bulk Updater

The **Hub Bulk Updater** main page puts every device's Hubitat **Room**, editable capability or custom attributes, and built-in or custom **Driver Preferences** into a single side-by-side matrix—sorted alphabetically (`A–Z, æ, ø, å`) by default so you can audit mismatched settings and apply paced hardware updates across dozens of devices in one pass.

![Hub Bulk Updater Device Matrix](images/main-page-matrix.png)

---

## Top Bar, KPI Cards & Live Status Strip

### Upper-Right Toolbar
- **`?` (`Overview & Quick Guide`)**: Hover or click to pin an inline quick-start guide covering automatic driver discovery, in-header filtering, click-to-copy, Smart Diff Skip, hardware sync, and Undo snapshots.
- **File Manager (`folder-tree` icon)**: Opens **Hubitat File Manager** in a new browser tab.
- **`Configure` (gear icon)**: Opens [Configuration & Mesh Safety](configuration.md) to adjust inter-device command pacing, auto-`configure()` behavior, OAuth tokens, and logging.

### 3-Column KPI Summary Cards
1. **Hub devices**: Displays your total discovered device count along with a breakdown of devices exposing editable attributes, devices exposing driver preferences, active Hubitat rooms, and any room/command-only devices (for example, `43 with attributes · 67 with preferences · 8 rooms`), plus a quick **Configure** pill button.
2. **Editable fields**: Shows the total number of distinct editable attributes and driver preferences discovered across your hub's active drivers (for example, `8 attributes · 27 driver preferences · 11 drivers`).
3. **Undo snapshots**: Shows how many pre-change rollback snapshots are currently stored (up to **15** saved), including the timestamp and device count of your most recent batch.

Directly below the KPI cards, a live status strip confirms available hub devices, your active default mesh pacing interval (default `75 ms`), and whether automatic `configure()` on preference updates is set to manual or automatic.

---

## Field View Modes, Column Summary Pills & Rare Columns

In the **Device Matrix** accordion header, three controls shape what columns and values are displayed:

- **Field View Mode Dropdown**:
  - **Attributes Only** *(Default)*: Displays editable device states (`switch`, `level`, `colorTemperature`, `hue`, `saturation`, `thermostatSetpoint`, `position`, and custom writable attributes), marked with a **blue** indicator dot.
  - **Both Attributes & Preferences**: Displays editable attributes side by side with built-in and custom driver preferences in one unified table.
  - **Driver Preferences Only**: Focuses exclusively on driver settings (ramp rates, power-restore modes, LED indicator colors, reporting intervals, motion timeouts, auto-off timers, driver logging toggles), marked with a **teal** indicator dot.
  - **Rooms, Default State & Commands**: Displays **100% of hub devices**—including notification-only child devices, sensors, button controllers, and virtual status devices—in a compact `[Select | Device | Room | Default State | Driver]` matrix for bulk Room assignment, bulk **Default Current State** (*Status* column attribute in Hubitat's Devices and Rooms views) selection, and Custom Commands. Whenever you search or filter in Attribute/Preference views and matching devices exist outside the current view, Hub Bulk Updater displays a 1-click button to reveal them in **Rooms, Default State & Commands**.
- **Reset**: Clears all active column header filters and restores rows immediately.
- **Reload**: Performs an instant, **zero-radio-traffic** database read of the latest stored attribute and preference values straight from Hubitat (displaying live `Reloading...` / `Reloaded` status directly inside the button).

### Live Column Summary Pills & `+N rare columns`
- **Live Column Summaries**: Beneath every attribute and preference column title, a live summary line aggregates values across your checked devices (or all visible rows when none are checked)—for example, `= 2703 K`, `= 80 %`, `Mixed: 2500 - 5000 K`, or `Mixed (3 values)`—so a single misconfigured bulb, dimmer, or sensor stands out immediately.
- **Checked-Device Column Scoping & `+N rare columns`**: Columns automatically scope to the capabilities and preferences supported by your checked devices (or visible rows). When viewing more than 5 devices, attributes or preferences exposed by only a single outlier device automatically collapse into a **`+N rare columns`** toggle pill below the bottom-right corner of the table to keep the matrix compact until you choose to expand them.

---

## Automatic Command & Preference Inspector

On first open (and whenever new drivers appear on your hub), Hub Bulk Updater's built-in **Command & Preference Inspector** (`HubBulkUpdaterInspector`) automatically authorizes your hub devices and introspects both **built-in** and **custom Groovy drivers**:

- Discovers human-readable driver preference titles, `bool` switches, `enum` dropdown option labels, string fields, and numeric `min..max` range constraints automatically across hardware/firmware variants (and per device on dynamic multi-model drivers)—showing a non-blocking `Scanning hub drivers...` pill while background introspection completes.
- Safely groups generic parameter keys (`configParam##`, `param##`) by normalized semantic title and compatible value domain (`enum` option value map or numeric range) so unrelated settings on different models sharing one driver never collide in the same column, while compatible settings across parameter numbers bulk-edit together and map back to each device's native `configParam##` key on save.
- Maps standard Hubitat capabilities alongside custom writable attribute setter commands (while automatically blocking sensitive credential-like fields such as `token`, `password`, `secret`, or `api_key`).
- Deduplicates capability, command, and preference schemas within a bounded `64 KB` cache so large device fleets load and filter quickly.

---

## Two-Row Header Filters, Sorting & Power Badges

Click **any** column title (**Device**, **Room**, **Default State**, **Driver**, or any **Editable Attribute** / **Driver Preference**) to sort alphabetically (`A–Z, æ, ø, å`) or numerically ascending/descending. Every column also provides inline filtering right inside the sticky second header row:

| Column | Filter Controls & Usage |
| :--- | :--- |
| **Select (`☐` / Filter icon)** | Header checkbox selects or clears all visible rows (**Shift+Click** row checkboxes to select a range). Click the **filter icon** underneath to toggle **Selected Only** mode and hide unchecked rows. |
| **Device** | **Search...** text box (matches device name, room, driver, protocol, and `battery` / `mains`), **All Categories** dropdown (*Battery Powered*, *Bulbs & Color Lights*, *Dimmers & Levels*, *Fans*, *Locks*, *Mains Powered*, *Sensors & Battery*, *Switches & Outlets*, *Thermostats & TRVs*, *Window Shades & Blinds*), and **All Protocols** dropdown (*Matter*, *Virtual*, *Virtual / LAN*, *Z-Wave*, *Zigbee*, *Hub Mesh / Linked*). |
| **Room** | Filter to any Hubitat **Room** or **No Room** (unassigned) devices. |
| **Default State** *(in Rooms, Default State & Commands view)* | Filter to **No Default State** (unset), **Has Value**, or any specific **Default Current State** attribute currently assigned on your hub. |
| **Driver** | Filter by **All Drivers** (exact driver type) and/or **All Capabilities** (any capability supported by the device). |
| **Attribute & Preference Columns** | `enum` and `bool` columns provide a clean dropdown (including **Has Value** and **n/a only**). Numeric and text columns accept exact values or comparison expressions: `80`, `=80`, `!=0`, `>50`, `>=75`, `<3000`, `<=2700`, `*` (any device with a value for the field), or `n/a` (unsupported or unset). |

### Inline Mains vs. Battery Power Badges
Before every device name, an inline power-source icon distinguishes **mains-powered** devices (plug icon, hover tooltip `Mains powered`) from **battery-powered** devices (battery icon with hover tooltip `Battery powered (XX%)`, highlighted automatically when battery level is `<= 20%`). This lets you spot sleepy battery sensors before queuing radio-intensive preference updates or hardware polls.

---

## Click-to-Copy & Sticky Bottom Bulk Update Row

Pinned to the bottom of the matrix (`tfoot`), the bulk update row lets you stage changes across any combination of Room, attributes, and driver preferences for your checked devices:

- **1-Click Template Copy**:
  - Click any row's **Device** or **Driver** cell to copy **all** of that device's current attribute and preference values into the sticky bottom row as a template.
  - Click any individual **Room**, **Default State**, **Attribute**, or **Driver Preference** cell to copy **just that single value** into the corresponding bottom-row control.
- **Mass Room & Default Current State Assignment**: Select any Hubitat Room (or `Unassigned`) from the bottom-row **Room** dropdown, or switch to **Rooms, Default State & Commands** and choose a **Default State** attribute (automatically scoped to attributes supported by the selected devices, or `Clear (Unset)`) to update Hubitat's Devices/Rooms *Status* attribute in one batch.
- **Live `min–max` Range Validation**: Numeric inputs display their discovered valid range as a placeholder (for example, `1500–9000` for `colorTemperature` or `0–100` for `level`) and highlight out-of-range entries immediately before execution can begin.
- **Blank Fields Stay Untouched**: Only fields where you enter or select a value are included in the update—every blank input or `—` dropdown is left completely untouched.

---

## Sensor, Button & Notification Devices Sub-Accordion

Directly below the editable matrix during Attribute and Preference views, the nested **Sensor, Button & Notification Devices** sub-accordion (`0 editable attributes & 0 driver preferences · Room, Default State & Command capable`) groups notification-only child devices, pure sensors, button controllers, and virtual status devices separately so they do not clutter attribute/preference columns—while providing full sorting, Default State pills, mains/battery power badges, and a 1-click **Open in Matrix** button that switches straight to **Rooms, Default State & Commands** for bulk Room assignment, Default Current State selection, or Custom Commands.

---

## `Review & Bulk Update` Diff Preview, Smart Diff Skip & Convergence Check

Clicking **Review & Bulk Update** in the sticky bottom row never fires commands blindly—it opens a per-device diff preview modal first so you can verify every planned change.

![Review & Bulk Update Per-Device Diff Preview](images/main-page-preview.png)

### What Happens During Review & Execution
1. **Per-Device Diff Preview**: Lists every checked device, its Room badge, and exact `current → target` pills (for example, `colorTemperature : 2703 K → 3000 K`), while consolidating related smart-bulb attributes (such as `colorTemperature` + `level`, or `hue` + `saturation` + `level`) into clean capability calls.
2. **Smart Diff Skip (with Force Re-Send Option)**: Any device whose stored attribute, Room, or driver preference **already matches** your target value is skipped automatically to save wireless mesh traffic and battery life. When needed, toggle **Also re-send values to devices that already match** inside the modal to force hardware re-transmission across every checked device.
3. **Real Hardware Driver `updated()` Lifecycle & 2-Stage Dynamic Preferences**: Saving Driver Preferences posts through Hubitat's real device preference lifecycle and invokes each driver's `updated()` method so hardware configuration parameters are actually sent to the device—automatically handling **2-stage dynamic gated preferences** (where enabling a parent toggle unlocks dependent child preferences on the second pass).
4. **Browser-Paced Execution & Automatic Convergence Verification**: Click **Approve & Update** to step through devices one at a time at your configured mesh pacing interval (`75 ms` default) with live per-row status updates (`Pending` → running → `Updated`) without blocking Hubitat HTTP worker threads. Right after the final device completes (`700 ms`), Hub Bulk Updater automatically re-reads Hubitat's live database and highlights converged cells in green for `6 seconds` so you can see immediately whether asynchronous wireless devices reported back the new target state.

---

## `Reload` vs. `Poll Hardware`, `Run Command` & `Undo History`

### `Reload` vs. `Advanced -> Poll Hardware`
- **Reload** *(Device Matrix header)*: Instant database read of Hubitat's latest cached states and preferences—**zero wireless mesh traffic** and zero battery drain. Use **Reload** 99% of the time.
- **Poll Hardware** *(inside the **Advanced** accordion)*: Sends paced over-the-air `refresh()` radio commands to checked devices (after presenting a wireless mesh & sleepy-battery impact confirmation dialog), then reloads fresh readings once devices respond.

### `Advanced -> Run Command`
Opens the bulk command runner modal for your checked devices:
- Lists every capability command and custom driver command supported across the selected devices (such as `configure()`, `on()`, `off()`, `flash()`, `presetLevel()`, or custom parameterized driver methods).
- Dynamically renders typed parameter inputs when a chosen command accepts arguments, then executes the command across each checked device at your configured mesh pacing interval with live per-device progress.

### `Undo History` (15 Pre-Change Snapshots)
Every approved **Review & Bulk Update** batch automatically records a pre-change snapshot before modifying a single device:
- Retains up to **15** bounded snapshots under the **Undo History** accordion, showing timestamp, affected device count, and a summary of changed fields.
- Clicking **Restore** on any snapshot restores each device's previous **Room assignment**, **Default Current State**, **Driver Preferences** (re-running driver `updated()`), and **Editable Attributes** (including color-mode-aware `CT` vs. `RGB` smart-bulb restoration) using the same mesh-safe per-device pacing.

---

[← Back to Overview](../README.md) · **Main Dashboard** · [Configuration & Mesh Safety](configuration.md)
