# Hub Bulk Updater for Hubitat Elevation

**Hub Bulk Updater** (`rcHubBulkUpdater`) lets you compare, audit, and bulk-update device states, room assignments, Default Current States, custom commands, and driver preferences across groups of **Hubitat Elevation** devices side by side—directly on your hub without opening dozens of device pages one by one.

![Hub Bulk Updater Device Matrix](docs/images/main-page-matrix.png)

---

## Documentation & Page Guides

| Guide | What It Covers |
| :--- | :--- |
| **[Device Matrix, Bulk Updates & Undo Guide](docs/main-page.md)** | KPI cards, **Field View** modes (`Attributes Only`, `Both Attributes & Preferences`, `Driver Preferences Only`, `Rooms, Default State & Commands`), live column summary pills & `+N rare columns`, two-row header filters (including `No Room`, `No Default State`, and `Has Value`) & mains/battery power badges, automatic variant-aware Command & Preference Inspector (with hardware-safe `configParam##` semantic grouping), click-to-copy & sticky bottom bulk row (with mass Room & Default Current State assignment + `min–max` validation), **Sensor, Button & Notification Devices**, **Review & Bulk Update** diff preview, **Smart Diff Skip**, post-update convergence check, **Reload** vs. **Poll Hardware**, **Run Command**, and 15-snapshot **Undo History**. |
| **[Configuration, Mesh Safety & Security](docs/configuration.md)** | All 3 collapsible **Configure** accordions with live summary badges: **Bulk Execution and Mesh Safety** (`0–500 ms` command pacing & optional auto-`configure()` after preference updates), **Security & OAuth Token** (`access_token` + `editor_key` rotation), and **Logging** (Info summaries & 30-minute auto-off Debug logging). |

---

## Key Features

1. **Stop Opening Devices One by One to Change Driver Preferences**
   Changing room assignments, ramp rates, power-restore modes, LED indicator colors, reporting thresholds, motion timeouts, auto-off timers, or driver logging across 20 switches, dimmers, or sensors normally requires opening and saving 20 separate device pages. Hub Bulk Updater puts every room, editable state, and driver preference into a single side-by-side matrix—triggering each driver's real `updated()` hardware lifecycle (including 2-stage dynamic gated preferences) in one pass.
2. **Spot Mismatched Settings Across Identical Devices Instantly**
   Every attribute and preference column header displays a live summary across your selected or visible devices (`= 80 %`, `Mixed: 2500 - 5000 K`, `Mixed (3 values)`), while inline comparison filters (`>50`, `<=3000`, `!=off`, `*`, `n/a`) immediately surface the one bulb, dimmer, or sensor configured differently from the rest.
3. **Zero Manual Preference Setup (Built-In, Custom & Dynamic Multi-Model Drivers)**
   Automatically authorizes all hub devices in the background and introspects both built-in and custom Groovy drivers across hardware/firmware variants (plus per-device inspection on dynamic drivers)—discovering preference titles, `enum` dropdown labels, numeric `min..max` ranges, and custom attribute setter commands automatically, while grouping generic `configParam##` settings safely by semantic title and compatible value domain so unrelated model parameters never collide.
4. **Battery vs. Mains Awareness & Mesh-Safe Radio Pacing**
   An inline power icon before every device name distinguishes mains-powered repeaters and actuators (`Mains powered`) from battery-powered devices (`Battery powered (XX%)`, highlighted when `<= 20%`). Updates automatically skip devices that already match your target value (**Smart Diff Skip**) and step one device at a time at your configured pacing interval to keep Zigbee, Z-Wave, and Matter meshes responsive.
5. **Safe Per-Device Diff Preview & 1-Click Undo Rollback**
   Clicking **Review & Bulk Update** always opens a per-device summary of exact changes before a single command is sent, and every approved batch automatically records a pre-change snapshot under **Undo History** so you can restore previous states and preferences in one click.

---

## Using the Device Matrix

### 1. Switching Views & Scoping Columns
- **Field View Mode**: Use the dropdown in the **Device Matrix** header to switch between **Attributes Only** (default, blue columns), **Both Attributes & Preferences**, **Driver Preferences Only** (teal columns), and **Rooms, Default State & Commands** (every device on your hub in a compact Room, Default Current State & Driver matrix, with automatic 1-click cross-view hints whenever active filters match devices outside the current view).
- **Checked-Device Column Scoping & Rare Columns**: Columns automatically scope to your checked devices (or visible rows when none are checked). When viewing more than 5 devices, attributes or preferences supported by only a single outlier device collapse into a `+N rare columns` toggle pill below the table so the matrix stays compact.
- **Sensor, Button & Notification Devices Sub-Accordion**: Devices that expose `0` editable attributes and `0` driver preferences (such as notification-only child devices, sensors, button controllers, and virtual status devices) are grouped cleanly inside the nested **Sensor, Button & Notification Devices** sub-accordion during Attribute/Preference views—with full sorting, Default State pills, power icons, and a 1-click **Open in Matrix** button to bulk-assign their Rooms, Default Current States, or run Custom Commands.

### 2. Filtering, Sorting & Selecting Devices
- **Click Any Column Header to Sort**: Sort alphabetically or numerically ascending/descending on **Device**, **Room**, **Default State**, **Driver**, or any **Editable Attribute** / **Driver Preference** column.
- **Inline Two-Row Header Filters**:
  - **Select Column**: Toggle **Selected Only** (`filter` icon) to focus exclusively on checked rows; **Shift+Click** row checkboxes to select or clear a range.
  - **Device Column**: Live text search (matches device name, room, Default State, driver, protocol, and `battery`/`mains`), **Category** dropdown (*Battery Powered*, *Bulbs & Color Lights*, *Dimmers & Levels*, *Fans*, *Locks*, *Mains Powered*, *Sensors & Battery*, *Switches & Outlets*, *Thermostats & TRVs*, *Window Shades & Blinds*), and **Protocol** dropdown (*Matter*, *Virtual*, *Virtual / LAN*, *Z-Wave*, *Zigbee*, *Hub Mesh / Linked*).
  - **Room, Default State & Driver Columns**: Filter by **Room** (including **No Room**), **Default State** (including **No Default State** and **Has Value**), **Driver**, or **Capability**.
  - **Attribute & Preference Columns**: Filter `enum`/`bool` columns via dropdown (including *Has Value* and *n/a only*) or filter numeric/text columns using `80`, `=80`, `!=0`, `>50`, `>=75`, `<3000`, `<=2700`, `*` (has value), or `n/a`.

### 3. 1-Click Copy, Review & Bulk Update
- **Click-to-Copy, Mass Room & Default Current State Assignment**: Click any **Device** or **Driver** cell to copy all of that device's current values into the sticky bottom row, click any **Room**, **Default State**, attribute, or preference cell to copy just that value, or assign checked devices to any Hubitat **Room** (or `Unassigned`) and **Default Current State** (scoped to attributes supported by the selected devices, or `Clear (Unset)`) from the bottom-row dropdowns.
- **Live Range Validation**: Numeric inputs in the bottom row display valid `min–max` placeholders and highlight out-of-range values before execution. Only fields with a value entered are updated; blank fields are left untouched.
- **Review, Hardware Sync, Smart Diff Skip & Convergence Verification**: Click **Review & Bulk Update** to inspect every planned per-device operation (including smart bulb command consolidation and real driver `updated()` preference saves with automatic 2-stage dynamic preference unlocking). Devices already matching the target value are skipped automatically unless you toggle **Also re-send values to devices that already match**. After execution completes, updated cells show a 6-second convergence check confirmation when the hub reports the new value.

### 4. Reload vs. Poll Hardware, Run Command & Undo History
- **Reload (Zero Radio Traffic)**: Reads the latest stored attribute and preference values straight from Hubitat's database instantaneously without generating wireless mesh traffic.
- **Advanced -> Poll Hardware**: Sends paced over-the-air `refresh()` radio commands across checked devices (after displaying a mesh/battery impact confirmation dialog) and reloads fresh readings.
- **Advanced -> Run Command**: Invokes any supported capability or custom driver command (such as `configure()`, `flash()`, or parameterized custom commands) across checked devices with live per-device progress.
- **Undo History**: Stores up to **15** pre-change snapshots (including previous Room assignments, Default Current States, driver preferences, and color-mode-aware CT vs. RGB bulb states) for 1-click paced rollback.

---

## How It Works

### 1. Modular App & `#include` Library Architecture
- Split across 1 app (`Hub Bulk Updater`) and 6 `#include` libraries (`UI`, `MatrixUI`, `MatrixJS`, `ActionsJS`, `Inspector`, `Executor`) for fast Groovy compilation and prewarmed immutable `/api/asset` CSS/JS bundles (`Cache-Control: private, max-age=31536000, immutable`).
- Deduplicates capability and command catalogs once per unique driver (`driverCatalog`), memoizes preference metadata per driver, and automatically prunes stale driver schemas and bounds `state` snapshot storage (`<= 48 KB` undo history, `<= 64 KB` driver schema cache).
- Drives multi-device command pacing asynchronously from the browser so Hubitat HTTP worker threads never block on server-side `pauseExecution()` sleeps.

### 2. Security, TLS & Hub Login Security Compatibility
- Enforces constant-time OAuth `access_token` verification (`HTTP 401`) on all endpoints plus separate `editor_key` write authorization (`HTTP 403`) in JSON request bodies on all state-mutating routes.
- Uses 100% origin-relative URLs and `<meta name="referrer" content="same-origin">` for seamless compatibility across HTTP, HTTPS / self-signed TLS, Hub Login Security (`HUBSESSION` on or off), and reverse proxies.
- Validates all preference keys against strict identifier patterns, blocks sensitive credential-like preference/attribute names (`token`, `password`, `secret`, `api_key`, etc.), bounds request collection sizes, and redacts credentials from all Hubitat log entries (with automatic 30-minute debug log shutoff).

---

## Hub Footprint, Memory & Storage

| Resource | Footprint & Bounds |
| :--- | :--- |
| **Code & HPM Bundle Size** | `1` App + `6` `#include` Libraries — **`406 KB`** Groovy source (`7,562` lines; **`~90 KB`** compressed HPM library `.zip`) |
| **File Manager Disk Storage** | **`0 KB`** (writes zero files to Hubitat File Manager) |
| **App `state` & Steady-State RAM** | **`~5–112 KB`** bounded app `state` (OAuth/editor keys plus up to `15` Undo snapshots capped at `48 KB` in `state.undoHistory` and up to `220` discovered driver/variant schemas capped at `64 KB` in `state.discoveredDriverSchemas`; UI bundle cache capped at `16` entries). *Platform compile note:* HPM install/update expands committed JVM memory (`freeOSMemory`) by `~12–20 MB` during `groovyc` compilation |
| **Background CPU & Timers** | **`0%` background CPU** — registers **`0` device event subscriptions and `0` scheduled background jobs** when the app page is closed |

---

## Installation

### Via Hubitat Package Manager (Recommended)
1. Open **Hubitat Package Manager (HPM)** on your hub.
2. Search for **Hub Bulk Updater** (via **Search by Keywords** or **Browse by Tags**), or select **Install** -> **From a URL** and paste:
   ```text
   https://raw.githubusercontent.com/rcconsult-hubitat/Hub_Bulk_Updater/main/packageManifest.json
   ```
3. Follow the prompts. HPM installs the **6 required libraries** (`Hub_Bulk_Updater_Libraries.zip`) plus **Hub Bulk Updater** and enables **OAuth** automatically.
4. Go to **Apps** -> **Add User App** -> **Hub Bulk Updater** — the app installs on first open and automatically discovers your hub devices and drivers.

### Manual Installation
1. In Hubitat's sidebar, open **Developer Tools** -> **Libraries Code** and add all 6 library `.groovy` files (`HubBulkUpdaterActionsJS.groovy`, `HubBulkUpdaterExecutor.groovy`, `HubBulkUpdaterInspector.groovy`, `HubBulkUpdaterMatrixJS.groovy`, `HubBulkUpdaterMatrixUI.groovy`, `HubBulkUpdaterUI.groovy`), or import `Hub_Bulk_Updater_Libraries.zip` via **Developer Tools** -> **Bundles**.
2. Open **Developer Tools** -> **Apps Code** -> **New App**, paste `Hub_Bulk_Updater.groovy`, and click **Save**.
3. Click **OAuth** in the top toolbar -> **Enable OAuth in App** -> **Update**.
4. Go to **Apps** -> **Add User App** -> **Hub Bulk Updater**.

---

## Configuration Reference

| Section | Setting | Default | Description |
| :--- | :--- | :--- | :--- |
| **Bulk Execution and Mesh Safety** | **Default Command Pacing Between Devices (`0`–`500 ms`)** | `75 ms` | Delay between consecutive per-device updates, hardware polls, custom commands, and Undo restores to prevent wireless mesh congestion. |
| **Bulk Execution and Mesh Safety** | **Automatically run `configure()` after updating Driver Preferences** | `Off` | When enabled, automatically invokes `configure()` on drivers that support it whenever one or more Driver Preferences are updated. |
| **Security & OAuth Token** | **Regenerate OAuth Token** | — | Immediately rotates both the OAuth `access_token` and write `editor_key`, invalidating any previously issued credentials. |
| **Logging** | **Enable Info Logging** | `On` | Logs a single summary entry per bulk update, custom command run, and Undo rollback. |
| **Logging** | **Enable Debug Logging** | `Off` | Enables verbose diagnostic logging and automatically turns itself off after 30 minutes. |

---

## Troubleshooting, Upgrades & Data Preservation

- **In-Place HPM Upgrades**: Updating via Hubitat Package Manager preserves your selected device pool, command pacing setting, OAuth/editor keys, and saved Undo snapshots automatically. See [CHANGELOG.md](CHANGELOG.md) for release history.
- **Uninstallation & Data Preservation**: Removing the app cleanly clears all runtime static caches and app `state` (without touching any existing Hubitat File Manager files or any device preferences/room assignments already applied to your devices).
- **Sensors & Devices Without Editable Driver Preferences**: Pure read-only sensors, button controllers, or virtual notification devices that expose `0` editable driver preferences appear under the **Sensor, Button & Notification Devices** summary sub-accordion and can be bulk-assigned to Rooms, Default Current States, or sent device commands (`refresh`, `configure`, etc.) by switching **Field View** to **Rooms, Default State & Commands**.
- **Battery-Powered / Sleepy Zigbee & Z-Wave Devices**: Driver preference writes saved to Hubitat's database take effect on the hub immediately, while radio configuration frames on sleepy battery sensors apply on the device's next wake-up interval (indicated by the battery power badge in the matrix).

---

## Repository Policy

This repository is a read-only release mirror maintained from the author's local workspace for **Hubitat Package Manager (HPM)** distribution. External Pull Requests and GitHub Issues are disabled.

## License

Released under the [MIT License](LICENSE).
