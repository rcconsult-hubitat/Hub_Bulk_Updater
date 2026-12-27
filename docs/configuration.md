[← Back to Overview](../README.md) · [Main Dashboard](main-page.md) · **Configuration & Mesh Safety**

---

# Configuration, Mesh Safety & Security — Hub Bulk Updater

Click **Configure** (on the **Hub devices** KPI card or via the top-right gear icon) to tune inter-device wireless mesh pacing, automatic driver `configure()` behavior after preference saves, OAuth credential rotation, and Hubitat logging.

![Hub Bulk Updater Configuration](images/configuration.png)

## Navigation & Live Summary Badges

- **UI2 Blue Back Arrow (`←`) & `Next` / `Done` Button**: Click the blue left arrow in the top Hubitat toolbar or the bottom-right action button to save your settings and return to the [Device Matrix](main-page.md).
- **3 Collapsible Accordions with Live `.rc-meta-pill` Badges**: Every section displays a live summary pill on the right (`Pacing: 75 ms · Auto-configure: Off`, `OAuth Active`, `Info On`) so you can verify all active settings at a glance even when panels are collapsed.

---

## 1. Bulk Execution and Mesh Safety

Controls how Hub Bulk Updater paces multi-device batches across Zigbee, Z-Wave, Matter, LAN, and virtual devices:

| Setting | Range / Type | Default | Description & When to Adjust |
| :--- | :--- | :--- | :--- |
| **Default Command Pacing Between Devices (`0` to `500 ms`)** | `0` – `500 ms` | `75 ms` | Wait time inserted between consecutive per-device updates during **Review & Bulk Update**, **Poll Hardware** (`refresh()`), **Run Command**, and **Undo History** rollbacks. Pacing is driven asynchronously from your browser so Hubitat HTTP threads never block on server-side sleeps. Keep `75–150 ms` for mixed Zigbee/Z-Wave meshes, increase to `200–500 ms` when updating large Z-Wave groups or older repeaters, or set `0–25 ms` for predominantly virtual/LAN setups. |
| **Automatically run `configure()` after updating Driver Preferences (when supported by the driver)** | Toggle (`On` / `Off`) | `Off` | Most Hubitat drivers already transmit hardware configuration parameters inside their `updated()` lifecycle method when preferences are saved. Enable this toggle only if you frequently bulk-edit drivers that require an explicit `configure()` command after `updated()` to push parameter changes over the air (can also be run on demand anytime via **Advanced -> Run Command -> `configure`**). |

---

## 2. Security & OAuth Token

Hub Bulk Updater protects all API routes with two-layer local authentication:
- **Constant-Time OAuth `access_token` Verification (`HTTP 401`)**: Required on every bootstrap, asset, and execution endpoint (compatible with HTTP, self-signed HTTPS/TLS, reverse proxies, and Hub Login Security).
- **Separate Write `editor_key` Authorization (`HTTP 403`)**: Required inside JSON request bodies on all state-mutating endpoints (bulk updates, custom commands, hardware polling, and Undo restores), alongside strict preference-key validation and automatic filtering of credential-like fields.

Clicking **Regenerate OAuth Token** immediately rotates **both** the OAuth `access_token` and the write `editor_key`, invalidating any previously open sessions or tokens immediately.

---

## 3. Logging

Controls what Hub Bulk Updater writes to **Hubitat Logs** (all entries are prefixed `[Hub Bulk Updater #<appId>]`, include both device display name and ID `'Device Name' (#<deviceId>)`, and automatically redact tokens and credentials):

- **Enable Info Logging** *(Default: `On`)*: Writes one concise summary entry per approved bulk update batch, bulk custom command run, hardware poll, or Undo rollback.
- **Enable Debug Logging** *(Default: `Off`)*: Enables verbose per-step diagnostic logging for troubleshooting driver introspection or command execution, and **automatically turns itself off after 30 minutes** so verbose logs never accumulate indefinitely.

---

[← Back to Overview](../README.md) · [Main Dashboard](main-page.md) · **Configuration & Mesh Safety**
