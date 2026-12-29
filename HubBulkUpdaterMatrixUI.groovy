library(
    name: "HubBulkUpdaterMatrixUI",
    namespace: "rcHubBulkUpdater",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Embedded Main-Page UI2 Device Matrix Card, Undo History Accordion, PrimeVue Dialogs, and Table CSS for Hub Bulk Updater."
)

// ============================================================================
// EMBEDDED MAIN-PAGE UI2 DEVICE MATRIX HTML, ACCORDIONS & CSS
// ============================================================================

def handleRenderMatrix() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) {
        warnLog("Rejected unauthorized request to /matrix")
        return render(status: 401, contentType: "text/html; charset=utf-8", data: "<h3>401 Unauthorized &mdash; Invalid or missing OAuth access_token.</h3>")
    }
    String parentMainHref = "/installedapp/configure/${app.id}/mainPage"
    String html = stripLibraryMarkers("""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="referrer" content="same-origin">
<meta http-equiv="refresh" content="0;url=${parentMainHref}">
<title>Hub Bulk Updater</title>
</head>
<body><p>Redirecting to <a href="${parentMainHref}" id="matrixTable">Hub Bulk Updater Main Page</a>...</p></body>
</html>""")
    return render(contentType: "text/html; charset=utf-8", data: html)
}

String renderMainPageMatrixAndAccordions(int initialDevCnt, int initialUndoCnt, Boolean inlinePoolSync) {
    String rawTok = (state.accessToken ?: "").toString()
    String editorKeySafe = (state.editorKey ?: "").toString()
    List<Map> seedCatalogList = DEVICE_POOL_CATALOG.collect { [input: (it.input as String), cap: (it.cap as String)] }

    Map bootMap = [
        appId         : (app.id ?: "").toString(),
        appLabel      : app.getLabel() ?: "Hub Bulk Updater",
        version       : APP_VERSION,
        apiBase       : "/apps/api/${app.id}",
        accessToken   : rawTok,
        editorKey     : editorKeySafe,
        inlinePoolSync: (inlinePoolSync == true),
        seedPoolCatalog: seedCatalogList,
        initialDevCnt : initialDevCnt
    ]
    String bootJson = safeInlineJson(bootMap)
    String mountFn = "_rcMountBulkUpdaterMain_${STATIC_BUNDLE_VERSION}"
    String jsUrl = getStaticAssetApiUrl("parent_js")
    String scriptBlockHtml = jsUrl
        ? """<script>(function(){var b=${bootJson},fn='${mountFn}',u='${jsUrl}';if(typeof window[fn]==='function'){window[fn](b);return;}var s=document.createElement('script');s.src=u;s.async=false;s.onload=function(){if(typeof window[fn]==='function')window[fn](b);};document.head.appendChild(s);})();</script>"""
        : """<script>(function(){${getParentDashboardBundleJs()}\nwindow['${mountFn}'](${bootJson});})();</script>"""

    return stripLibraryMarkers("""
<details id="deviceMatrixCard" class="p-card p-component border-1 surface-border border-round-lg shadow-none mb-3 hubitat-accordion" data-pc-name="card" data-pc-section="root" open>
  <summary>
    <div class="hubitat-summary-left flex align-items-center">
      <span>Device Matrix</span>
      <span class="rc-help-trigger" tabindex="0"><i class="fa-regular fa-circle-question text-base"></i><span class="rc-help-popup">All built-in and custom driver preferences (including dynamic per-model <code>configParam##</code> settings with hardware-safe semantic grouping), custom attribute setters, Hubitat Rooms, Default Current States, and battery vs. mains power indicators are discovered automatically from your hub. Switch to <strong>Rooms, Default State &amp; Commands</strong> anytime to include sensor, button, and notification-only devices for bulk Room assignment, Default Current State selection, or custom commands. Filter directly inside any column header (Selected Only under Select, Search / Category / Protocol under Device, Room including <strong>No Room</strong> under Room, Default State including <strong>No Default State</strong> under Default State, Driver / Capability under Driver, or per-column attribute/preference values), click any column title to sort, click a <strong>Device</strong>, <strong>Driver</strong>, <strong>Room</strong>, <strong>Default State</strong>, or value cell to copy values into the bottom row, and click <strong>Review &amp; Bulk Update</strong> to preview and run per-device updates live.</span></span>
    </div>
    <div class="hubitat-summary-right">
      <div id="hbuSummaryControls" class="hbu-summary-controls flex flex-wrap align-items-center gap-2">
        <select id="fieldViewFilter" class="rc-pv-select rc-pv-select-compact" aria-label="Field View Mode">
          <option value="attrs" selected>Attributes Only</option>
          <option value="both">Both Attributes &amp; Preferences</option>
          <option value="prefs">Driver Preferences Only</option>
          <option value="rooms">Rooms, Default State &amp; Commands</option>
        </select>
        <button type="button" id="resetFiltersBtn" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn white-space-nowrap" title="Reset all column header filters">
          <span class="p-button-icon p-button-icon-left fa-regular fa-filter-slash"></span><span class="p-button-label">Reset</span>
        </button>
        <span id="refreshStateBtnWrap" class="hbu-btn-tip-wrap" title="Instant database read of latest stored attribute and preference values (zero radio traffic)">
          <button type="button" id="refreshStateBtn" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn white-space-nowrap" title="Instant database read of latest stored attribute and preference values (zero radio traffic)">
            <span id="refreshStateBtnIcon" class="p-button-icon p-button-icon-left fa-regular fa-arrows-rotate"></span><span id="refreshStateBtnLabel" class="p-button-label">Reload</span>
          </button>
        </span>
      </div>
      <span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span>
    </div>
  </summary>

  <div class="rc-accordion-body">
    <div id="matrixTableWrap" class="rc-matrix-table-scroll p-datatable p-component p-datatable-sm p-datatable-hoverable-rows border-1 surface-border border-round-lg">
      <table id="matrixTable" class="rc-matrix-table p-datatable-table">
        <thead id="matrixThead" class="p-datatable-thead"></thead>
        <tbody id="matrixTbody" class="p-datatable-tbody"></tbody>
        <tfoot id="matrixTfoot"></tfoot>
      </table>
      <div id="emptyMatrixState" class="p-4 text-center text-600 text-sm" style="display:none;"></div>
    </div>

    <div class="flex flex-wrap align-items-center justify-content-between gap-2 px-1 text-sm text-600">
      <div class="flex flex-wrap align-items-center gap-3">
        <span id="legendAttrDotWrap" class="rc-legend-item"><span class="rc-legend-dot rc-dot-attr"></span>Editable Attributes</span>
        <span id="legendPrefDotWrap" class="rc-legend-item" style="display:none;"><span class="rc-legend-dot rc-dot-pref"></span>Driver Preferences</span>
        <span id="driverSyncStatusPill" class="rc-meta-pill text-sm" style="display:none;"><i class="fa-regular fa-spinner fa-spin"></i><span>Scanning hub drivers...</span></span>
      </div>
      <div class="flex flex-wrap align-items-center gap-2 ml-auto">
        <button type="button" id="hiddenViewMatchesBtn" class="rc-rare-cols-pill" data-switch-field-view="rooms" style="display:none;"></button>
        <button type="button" id="toggleRareColsBtn" class="rc-rare-cols-pill" style="display:none;"></button>
      </div>
    </div>

    <details id="readOnlyDevicesAccordion" class="p-card p-component border-1 surface-border border-round-lg shadow-none hubitat-accordion rc-sub-accordion">
      <summary>
        <div class="hubitat-summary-left flex align-items-center gap-2">
          <span>Sensor, Button &amp; Notification Devices</span>
          <span id="readOnlyDevicesBadge" class="rc-meta-pill">0 devices</span>
        </div>
        <div class="hubitat-summary-right">
          <span class="text-sm text-500 font-normal">0 editable attributes &amp; 0 driver preferences &middot; Room, Default State &amp; Command capable</span>
          <span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span>
        </div>
      </summary>
      <div class="rc-sub-accordion-body">
        <div class="rc-sub-accordion-banner flex flex-wrap align-items-center justify-content-between gap-3">
          <div class="flex align-items-center gap-3 flex-1 min-w-0">
            <span class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-2rem h-2rem p-tag p-tag-info" aria-hidden="true"><i class="fa-regular fa-circle-info text-sm"></i></span>
            <div class="text-sm text-600 line-height-3">Devices listed below expose <strong>0 editable attributes</strong> and <strong>0 driver preferences</strong> (such as notification-only child devices, sensors, button controllers, or virtual status devices). They are hidden in Attribute and Preference views to keep columns compact, while remaining fully editable for <strong>Room assignments</strong>, <strong>Default Current State</strong>, and <strong>Custom Commands</strong> in <strong>Rooms, Default State &amp; Commands</strong> view.</div>
          </div>
          <button type="button" class="p-button p-component reliability-action-button p-button-rounded rc-sensor-mini-btn white-space-nowrap flex-shrink-0" data-switch-field-view="rooms" title="Show all hub devices in the Device Matrix to assign Rooms, Default Current State, or run Custom Commands">
            <span class="p-button-icon p-button-icon-left fa-regular fa-bed-front"></span><span class="p-button-label">Open in Matrix</span>
          </button>
        </div>
        <div id="readOnlyDevicesListBox"></div>
      </div>
    </details>
  </div>
</details>

<details id="advancedAccordion" class="p-card p-component border-1 surface-border border-round-lg shadow-none mb-3 hubitat-accordion" data-pc-name="card" data-pc-section="root">
  <summary>
    <div class="hubitat-summary-left"><span>Advanced</span></div>
    <span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span>
  </summary>
  <div class="rc-accordion-body flex flex-column gap-3">
    <div class="surface-card border-1 surface-border border-round-lg p-3 flex flex-column lg:flex-row align-items-stretch lg:align-items-center justify-content-between gap-3">
      <div class="flex align-items-start gap-3 flex-1 min-w-0">
        <div class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem p-tag p-tag-warning" aria-hidden="true"><i class="fa-regular fa-satellite-dish text-xl"></i></div>
        <div class="flex-1 min-w-0">
          <div class="font-semibold text-900 text-base">Poll Hardware</div>
          <p class="text-sm text-600 m-0 mt-1 line-height-3">Send paced over-the-air <code>refresh()</code> radio commands to checked devices (or all visible editable devices if none are checked) to request fresh hardware state reports. Unlike <strong>Reload</strong> (an instant zero-radio database read), polling generates burst Zigbee, Z-Wave, or Matter mesh traffic that can briefly delay automations, is ignored by sleepy battery sensors until wake-up, and consumes battery on listening wireless devices.</p>
        </div>
      </div>
      <div class="flex flex-wrap align-items-center gap-2 flex-shrink-0">
        <span id="pollHardwareBtnWrap" class="hbu-btn-tip-wrap" title="Send over-the-air refresh() radio commands to checked devices (opens confirmation dialog)">
          <button type="button" id="pollHardwareBtn" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0" title="Send over-the-air refresh() radio commands to checked devices (opens confirmation dialog)">
            <span id="pollHardwareBtnIcon" class="p-button-icon p-button-icon-left fa-regular fa-satellite-dish"></span><span id="pollHardwareBtnLabel" class="p-button-label">Poll Hardware</span>
          </button>
        </span>
      </div>
    </div>
    <div class="surface-card border-1 surface-border border-round-lg p-3 flex flex-column lg:flex-row align-items-stretch lg:align-items-center justify-content-between gap-3">
      <div class="flex align-items-start gap-3 flex-1 min-w-0">
        <div class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem p-tag p-tag-info" aria-hidden="true"><i class="fa-regular fa-terminal text-xl"></i></div>
        <div class="flex-1 min-w-0">
          <div class="font-semibold text-900 text-base">Run Command</div>
          <p class="text-sm text-600 m-0 mt-1 line-height-3">Invoke any supported capability or custom driver command (such as <code>configure()</code>, <code>presetLevel()</code>, or <code>flash()</code>) across all checked devices using your configured mesh pacing interval.</p>
        </div>
      </div>
      <div class="flex flex-wrap align-items-center gap-2 flex-shrink-0">
        <button type="button" id="runCustomCmdBtn" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0" title="Run any supported capability or custom driver command on checked devices">
          <span class="p-button-icon p-button-icon-left fa-regular fa-terminal"></span><span class="p-button-label">Run Command</span>
        </button>
      </div>
    </div>
  </div>
</details>

<details id="undoHistoryAccordion" class="p-card p-component border-1 surface-border border-round-lg shadow-none mb-3 hubitat-accordion" data-pc-name="card" data-pc-section="root">
  <summary>
    <div class="hubitat-summary-left"><span>Undo History</span></div>
    <div class="hubitat-summary-right">
      <span id="undoHistorySummaryBadge" class="text-sm text-500 font-normal">${initialUndoCnt} snapshot${initialUndoCnt == 1 ? '' : 's'}</span>
      <span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span>
    </div>
  </summary>
  <div class="rc-accordion-body">
    <div id="undoHistoryListBox" class="flex flex-column gap-2"></div>
  </div>
</details>

<div id="rcMatrixDialog" class="p-dialog-mask p-component-overlay p-component-overlay-enter rc-modal-overlay" data-pc-section="mask" style="display:none;">
  <div class="p-dialog p-component hubitat-confirm-dialog rc-matrix-dialog-box" role="dialog" aria-labelledby="rcMatrixDialogTitle" aria-modal="true" style="display:flex;flex-direction:column;pointer-events:auto;">
    <div class="p-dialog-header">
      <span id="rcMatrixDialogTitle" class="p-dialog-title">Dialog</span>
      <div class="p-dialog-header-icons">
        <button id="rcMatrixDialogCloseBtn" class="p-dialog-header-icon p-dialog-header-close p-link" aria-label="Close" type="button"><i class="fa-regular fa-xmark"></i></button>
      </div>
    </div>
    <div id="rcMatrixDialogBody" class="p-dialog-content rc-matrix-dialog-body"></div>
    <div id="rcMatrixDialogFoot" class="p-dialog-footer"></div>
  </div>
</div>

${scriptBlockHtml}
""")
}

String getMatrixExtraCssBlock() {
    return '''
.hbu-summary-controls { font-size: 1rem; font-weight: 400; cursor: default; }
.hbu-hdr-flt-group { display: flex; align-items: center; flex-wrap: nowrap; gap: 0.375rem; width: 100%; min-width: 0; }
.hbu-hdr-flt-group > .hbu-hdr-flt-dd { flex: 1 1 0; min-width: 140px; }
.hbu-hdr-flt-group > .hbu-hdr-flt-dd.hbu-hdr-flt-dd-driver,
.hbu-hdr-flt-group > .hbu-hdr-flt-dd.hbu-hdr-flt-dd-capability,
.hbu-hdr-flt-group > .hbu-hdr-flt-dd:has([data-hdr-filter="driver"]),
.hbu-hdr-flt-group > .hbu-hdr-flt-dd:has([data-hdr-filter="capability"]) { min-width: 155px; }
.hbu-sticky-dev .hbu-hdr-flt-group > .hbu-hdr-flt-dd { min-width: 140px; }
.hbu-sticky-dev .rc-pv-dropdown-bulk { min-width: 140px !important; }
.hbu-hdr-search-wrap { position: relative; display: inline-flex; align-items: center; flex: 1 1 140px; min-width: 136px; }
.hbu-hdr-search-ico { position: absolute; left: 0.875rem; font-size: 0.875rem; color: var(--text-color-secondary, var(--text-secondary)); pointer-events: none; z-index: 2; }
input.hbu-bulk-in.hbu-hdr-search-in { padding: 0 0.75rem 0 2.25rem !important; height: 2.4rem !important; min-height: 2.4rem !important; border-radius: 1.5rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; }
.hbu-hdr-search-wrap:has(#hdrClearSearchBtn:not([hidden]):not([style*="display:none"]):not([style*="display: none"])) input.hbu-bulk-in.hbu-hdr-search-in { padding-right: 2rem !important; }
input.hbu-bulk-in.hbu-hdr-col-in { height: 2.4rem !important; min-height: 2.4rem !important; border-radius: 1.5rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; padding: 0 0.75rem !important; min-width: 5.5rem !important; }
.hbu-col-flt-row .rc-pv-dropdown-bulk { height: 2.4rem !important; min-height: 2.4rem !important; border-radius: 1.5rem !important; min-width: 8rem !important; }
.hbu-col-flt-row .rc-pv-dropdown-bulk .p-dropdown-label { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; padding: 0 0.25rem 0 0.75rem !important; }
.hbu-hdr-clear-btn {
  position: absolute; right: 0.5rem; border: none !important; background: transparent !important;
  color: var(--text-color-secondary, var(--text-secondary)); cursor: pointer; padding: 0.25rem;
  display: inline-flex; align-items: center; justify-content: center;
  font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; z-index: 2; line-height: 1;
}
.hbu-hdr-clear-btn:hover { color: var(--text-color, var(--text-primary)); }
.hbu-chk-flt-btn {
  width: 2.4rem; height: 2.4rem; border-radius: 999px; border: 1px solid var(--surface-border, var(--border-color));
  background: var(--surface-card, var(--bg-primary)); color: var(--text-color-secondary, var(--text-secondary));
  display: inline-flex; align-items: center; justify-content: center; cursor: pointer;
  font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; padding: 0;
}
.hbu-chk-flt-btn:hover { border-color: var(--primary-color, #3f51b5); color: var(--primary-color, #3f51b5); }
.hbu-chk-flt-btn.is-active {
  background: var(--primary-color, #3f51b5) !important; border-color: var(--primary-color, #3f51b5) !important; color: var(--primary-color-text, #ffffff) !important;
}
.rc-meta-room { flex-shrink: 0; }
.rc-inline-link-btn { border: none; background: transparent; color: var(--primary-color, #3f51b5); font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 600; cursor: pointer; padding: 0; text-decoration: none; }
.rc-inline-link-btn:hover { text-decoration: underline; }

.rc-legend-item { display: inline-flex; align-items: center; gap: 0.375rem; }
.rc-legend-dot { width: 0.625rem; height: 0.625rem; border-radius: 50%; display: inline-block; }
.rc-dot-attr { background: #2563eb; }
.rc-dot-pref { background: #0d9488; }
.rc-rare-cols-pill {
  display: inline-flex; align-items: center; justify-content: center; vertical-align: middle; gap: 0.375rem;
  padding: 0.25rem 0.75rem; border-radius: 999px;
  font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 600; cursor: pointer; line-height: 1.25;
  border: 1px solid color-mix(in srgb, var(--primary-color, #3f51b5) 38%, var(--surface-border, #dee2e6));
  background: color-mix(in srgb, var(--primary-color, #3f51b5) 10%, var(--surface-card, #ffffff));
  color: var(--primary-color, #3f51b5); transition: filter 0.12s ease;
}
.rc-rare-cols-pill:hover { filter: brightness(0.95); }
.rc-rare-cols-pill.is-active, .rc-filter-toggle-active {
  background: var(--primary-color, #3f51b5) !important; color: var(--primary-color-text, #ffffff) !important; border-color: var(--primary-color, #3f51b5) !important;
}

/* Standard Nested Sub-Accordion (Read-Only Devices inside Device Matrix) */
details.rc-sub-accordion { overflow: visible; margin-bottom: 0 !important; background: var(--surface-card, var(--bg-primary)); }
details.rc-sub-accordion > summary { padding: 0.75rem 1rem !important; font-size: 1rem !important; font-weight: 600 !important; background: var(--surface-ground, rgba(128, 128, 128, 0.06)) !important; border-radius: var(--border-radius, 0.5rem) !important; }
details.rc-sub-accordion[open] > summary { padding-bottom: 0.75rem !important; border-bottom: 1px solid var(--surface-border, var(--border-color)) !important; border-bottom-left-radius: 0 !important; border-bottom-right-radius: 0 !important; }
.rc-sub-accordion-body { padding: 1.25rem; display: flex; flex-direction: column; gap: 0.75rem; width: 100%; box-sizing: border-box; background: var(--surface-card, var(--bg-primary)); border-bottom-left-radius: var(--border-radius, 0.5rem); border-bottom-right-radius: var(--border-radius, 0.5rem); }
.rc-sub-accordion-banner { padding: 0.75rem 1rem; border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); background: var(--surface-ground, rgba(128, 128, 128, 0.04)); }

/* Standard PrimeVue DataTable Styling (Horizontal Row Dividers, Standard Sort Icons & Hover) */
.rc-readonly-list-wrap { width: 100%; overflow-x: auto; background: var(--surface-card, var(--bg-primary)); border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); }
.rc-readonly-table { width: 100%; border-collapse: collapse; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; text-align: left; }
.rc-readonly-table th {
  position: sticky; top: 0; z-index: 6; background: var(--th-sticky-bg) !important;
  color: var(--text-color, var(--text-primary)); font-size: 0.875rem; font-weight: 600;
  padding: 0.75rem 1rem; border-top: none !important; border-left: none !important; border-right: none !important;
  border-bottom: 1px solid var(--surface-border, var(--border-color)); white-space: nowrap;
}
.rc-readonly-table td {
  padding: 0.75rem 1rem; border-top: none !important; border-left: none !important; border-right: none !important;
  border-bottom: 1px solid var(--surface-border, var(--border-color));
  vertical-align: middle; color: var(--text-color, var(--text-primary));
}
.rc-readonly-table tbody tr:last-child td { border-bottom: none; }
.rc-readonly-table tbody tr:hover td { background: var(--surface-hover, rgba(128, 128, 128, 0.08)); }

.rc-matrix-table-scroll { width: 100%; max-height: calc(100vh - 510px); min-height: 250px; overflow: auto; background: var(--surface-card, var(--bg-primary)); }
.rc-matrix-table { width: 100%; min-width: 100%; border-collapse: separate; border-spacing: 0; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; text-align: left; }
.rc-matrix-table th, .rc-matrix-table td {
  padding: 0.5rem 0.75rem; border-left: none; border-right: none;
  border-bottom: 1px solid var(--surface-border, var(--border-color)); vertical-align: middle; white-space: nowrap;
}
.rc-matrix-table tbody td { border-top: none !important; }
.rc-matrix-table thead tr.hbu-col-hdr-row th {
  position: sticky; top: 0; z-index: 12; background: var(--th-sticky-bg) !important;
  color: var(--text-color, var(--text-primary)); border-bottom: none; padding-top: 0.625rem; padding-bottom: 0.25rem;
}
.rc-matrix-table thead tr.hbu-col-flt-row th {
  position: sticky; top: var(--hbu-hdr-r1-h, 52px); z-index: 11; background: var(--th-sticky-bg) !important;
  color: var(--text-color, var(--text-primary)); padding-top: 0.25rem; padding-bottom: 0.625rem;
  border-top: none; border-bottom: 1px solid var(--surface-border, var(--border-color)); font-weight: 400;
}
.rc-th-inner { display: inline-flex; align-items: center; gap: 0.375rem; width: 100%; vertical-align: middle; }
th.rc-sortable-th { cursor: pointer; user-select: none; transition: background-color 0.12s ease, color 0.12s ease, filter 0.12s ease; }
th.rc-sortable-th:not(.hbu-th-attr):not(.hbu-th-pref):hover { background: var(--th-sticky-hover-bg) !important; }
th.rc-sortable-th:not(.hbu-th-attr):not(.hbu-th-pref).is-sorted,
th.p-sortable-column:not(.hbu-th-attr):not(.hbu-th-pref).p-highlight {
  background: var(--th-sticky-sorted-bg) !important; color: var(--highlight-text-color, var(--primary-color, #3f51b5)) !important;
}
th.hbu-th-attr.rc-sortable-th:hover, th.hbu-th-pref.rc-sortable-th:hover { filter: brightness(0.96); }
[data-theme="dark"] th.hbu-th-attr.rc-sortable-th:hover, [data-hubitat-theme="dark"] th.hbu-th-attr.rc-sortable-th:hover,
[data-theme="dark"] th.hbu-th-pref.rc-sortable-th:hover, [data-hubitat-theme="dark"] th.hbu-th-pref.rc-sortable-th:hover { filter: brightness(1.12); }
.rc-sort-icon { font-size: 0.75rem; opacity: 0.45; margin-left: auto; flex-shrink: 0; }
th.rc-sortable-th.is-sorted .rc-sort-icon { opacity: 1; }

/* Color-Graded Editable Attributes (Blue) vs Driver Preferences (Teal/Emerald) */
.rc-matrix-table thead th.hbu-th-attr {
  background: #e6effe !important; color: #1e3a8a !important;
}
.rc-matrix-table thead th.hbu-th-attr.is-sorted {
  background: color-mix(in srgb, #2563eb 24%, #e6effe) !important; color: #1e3a8a !important;
}
.rc-matrix-table thead tr.hbu-col-hdr-row th.hbu-th-attr { border-top: 3px solid #2563eb; }
[data-theme="dark"] .rc-matrix-table thead th.hbu-th-attr, [data-hubitat-theme="dark"] .rc-matrix-table thead th.hbu-th-attr {
  background: #172554 !important; color: #dbeafe !important;
}
[data-theme="dark"] .rc-matrix-table thead th.hbu-th-attr.is-sorted, [data-hubitat-theme="dark"] .rc-matrix-table thead th.hbu-th-attr.is-sorted {
  background: color-mix(in srgb, #60a5fa 26%, #172554) !important; color: #eff6ff !important;
}
[data-theme="dark"] .rc-matrix-table thead tr.hbu-col-hdr-row th.hbu-th-attr, [data-hubitat-theme="dark"] .rc-matrix-table thead tr.hbu-col-hdr-row th.hbu-th-attr { border-top-color: #60a5fa; }
.rc-matrix-table tbody td.hbu-td-attr { background: rgba(37, 99, 235, 0.03); }
[data-theme="dark"] .rc-matrix-table tbody td.hbu-td-attr, [data-hubitat-theme="dark"] .rc-matrix-table tbody td.hbu-td-attr { background: rgba(96, 165, 250, 0.045); }

.rc-matrix-table thead th.hbu-th-pref {
  background: #def7f3 !important; color: #115e59 !important;
}
.rc-matrix-table thead th.hbu-th-pref.is-sorted {
  background: color-mix(in srgb, #0d9488 24%, #def7f3) !important; color: #115e59 !important;
}
.rc-matrix-table thead tr.hbu-col-hdr-row th.hbu-th-pref { border-top: 3px solid #0d9488; }
[data-theme="dark"] .rc-matrix-table thead th.hbu-th-pref, [data-hubitat-theme="dark"] .rc-matrix-table thead th.hbu-th-pref {
  background: #133836 !important; color: #ccfbf1 !important;
}
[data-theme="dark"] .rc-matrix-table thead th.hbu-th-pref.is-sorted, [data-hubitat-theme="dark"] .rc-matrix-table thead th.hbu-th-pref.is-sorted {
  background: color-mix(in srgb, #2dd4bf 26%, #133836) !important; color: #f0fdfa !important;
}
[data-theme="dark"] .rc-matrix-table thead tr.hbu-col-hdr-row th.hbu-th-pref, [data-hubitat-theme="dark"] .rc-matrix-table thead tr.hbu-col-hdr-row th.hbu-th-pref { border-top-color: #2dd4bf; }
.rc-matrix-table tbody td.hbu-td-pref { background: rgba(13, 148, 136, 0.045); }
[data-theme="dark"] .rc-matrix-table tbody td.hbu-td-pref, [data-hubitat-theme="dark"] .rc-matrix-table tbody td.hbu-td-pref { background: rgba(45, 212, 191, 0.06); }

/* Sticky Left Columns */
.hbu-sticky-chk { position: sticky !important; left: 0; width: 44px !important; min-width: 44px !important; max-width: 44px !important; padding-left: 0 !important; padding-right: 0 !important; box-sizing: border-box !important; text-align: center !important; z-index: 6; background: var(--surface-card, var(--bg-primary)); }
.hbu-sticky-dev { position: sticky !important; left: var(--hbu-chk-w, 44px); min-width: 470px; max-width: 530px; z-index: 6; background: var(--surface-card, var(--bg-primary)); border-right: 1px solid var(--surface-border, var(--border-color)) !important; }
#hbuSummaryControls .p-dropdown.rc-pv-dropdown-compact { min-width: 19rem !important; }
thead tr.hbu-col-hdr-row .hbu-sticky-chk, thead tr.hbu-col-hdr-row .hbu-sticky-dev { z-index: 17 !important; }
thead tr.hbu-col-flt-row .hbu-sticky-chk, thead tr.hbu-col-flt-row .hbu-sticky-dev { z-index: 16 !important; }

/* Sticky Bottom Bulk Update Row */
.rc-matrix-table tfoot tr.hbu-bulk-footer-row td {
  position: sticky; bottom: 0; z-index: 13; background: var(--th-sticky-bg) !important;
  border-top: 2px solid var(--primary-color, #3f51b5) !important; border-bottom: none; padding: 0.5rem 0.75rem;
}
.rc-matrix-table tfoot td.hbu-sticky-chk, .rc-matrix-table tfoot td.hbu-sticky-dev { z-index: 17 !important; background: var(--th-sticky-bg) !important; }
.rc-matrix-table tfoot td.hbu-foot-attr { background: #eef4ff !important; }
[data-theme="dark"] .rc-matrix-table tfoot td.hbu-foot-attr, [data-hubitat-theme="dark"] .rc-matrix-table tfoot td.hbu-foot-attr { background: #162144 !important; }
.rc-matrix-table tfoot td.hbu-foot-pref { background: #e8faf7 !important; }
[data-theme="dark"] .rc-matrix-table tfoot td.hbu-foot-pref, [data-hubitat-theme="dark"] .rc-matrix-table tfoot td.hbu-foot-pref { background: #122f2e !important; }

.hbu-col-title { font-weight: 600; font-size: 0.875rem; display: flex; align-items: center; gap: 0.375rem; width: 100%; }
.hbu-col-sub { font-size: 0.75rem; font-weight: 400; color: var(--text-color-secondary, var(--text-secondary)); margin-top: 0.125rem; }
.hbu-col-sub.is-mixed { color: #d97706; font-weight: 600; }
[data-theme="dark"] .hbu-col-sub.is-mixed, [data-hubitat-theme="dark"] .hbu-col-sub.is-mixed { color: #fbbf24; }
.hbu-col-sub.is-uniform { color: #15803d; }
[data-theme="dark"] .hbu-col-sub.is-uniform, [data-hubitat-theme="dark"] .hbu-col-sub.is-uniform { color: #4ade80; }

.hbu-bulk-in, .hbu-bulk-sel {
  contain: inline-size; height: 2.25rem !important; min-height: 2.25rem !important; margin: 0 !important; padding: 0 0.75rem !important;
  line-height: 1.25 !important; box-sizing: border-box !important; vertical-align: middle;
  border-radius: 1.5rem !important; border: 1px solid var(--surface-border, var(--border-color)) !important;
  background: var(--surface-card, var(--bg-primary)) !important; color: var(--text-color, var(--text-primary)) !important;
  font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 0.875rem !important; font-weight: 400 !important;
  width: 100% !important; min-width: 5.5rem !important; outline: none;
}
.hbu-bulk-in::-webkit-outer-spin-button, .hbu-bulk-in::-webkit-inner-spin-button { -webkit-appearance: none; margin: 0; }
.hbu-bulk-in[type="number"] { -moz-appearance: textfield; }
.hbu-bulk-in:focus, .hbu-bulk-sel:focus { border-color: var(--primary-color, #3f51b5) !important; }
.hbu-bulk-in.is-filled, .hbu-bulk-sel.is-filled {
  border: 1.5px solid var(--primary-color, #3f51b5) !important; font-weight: 600 !important;
  background: color-mix(in srgb, var(--primary-color, #3f51b5) 10%, var(--surface-card, #ffffff)) !important;
}
.hbu-bulk-in.is-invalid {
  border: 1.5px solid #dc2626 !important; color: #dc2626 !important;
  background: rgba(220, 38, 38, 0.09) !important;
}
[data-theme="dark"] .hbu-bulk-in.is-invalid, [data-hubitat-theme="dark"] .hbu-bulk-in.is-invalid { color: #f87171 !important; border-color: #f87171 !important; }
.rc-pv-dropdown-bulk {
  height: 2.4rem !important; min-height: 2.4rem !important; width: 100% !important; min-width: 8rem !important;
  background: var(--surface-card, var(--bg-primary)) !important; border: 1px solid var(--surface-border, var(--border-color)) !important;
  border-radius: 1.5rem !important; align-items: center !important; box-shadow: none !important;
}
#matrixTfoot .rc-pv-dropdown-cell { min-width: 7.75rem !important; }
#matrixTfoot td.hbu-foot-room .rc-pv-dropdown-cell, .hbu-foot-room .rc-pv-dropdown-cell { min-width: 9.5rem !important; }
.rc-pv-dropdown-bulk .p-dropdown-label {
  width: auto !important; flex: 1 1 auto !important; height: auto !important; align-self: center !important;
  padding: 0 0.25rem 0 0.75rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; font-weight: 400 !important;
  line-height: 1.25 !important; color: var(--text-color, var(--text-primary)) !important;
}
.rc-pv-dropdown-bulk .p-dropdown-trigger { width: 1.875rem !important; }
.rc-pv-dropdown-bulk.p-focus, .rc-pv-dropdown-bulk:focus-within,
.rc-pv-dropdown-cell.p-focus, .rc-pv-dropdown-cell:focus-within { border-color: var(--primary-color, #3f51b5) !important; }
.rc-pv-dropdown-bulk.is-filled, .rc-pv-dropdown-cell.is-filled {
  border: 1.5px solid var(--primary-color, #3f51b5) !important;
  background: color-mix(in srgb, var(--primary-color, #3f51b5) 10%, var(--surface-card, #ffffff)) !important;
}
.rc-pv-dropdown-bulk.is-filled .p-dropdown-label, .rc-pv-dropdown-cell.is-filled .p-dropdown-label { font-weight: 600 !important; }

.rc-matrix-table tbody tr:hover td { background: var(--surface-hover, rgba(128, 128, 128, 0.08)); }
.rc-matrix-table tbody tr:hover td.hbu-td-attr { background: color-mix(in srgb, #2563eb 7%, var(--surface-hover, rgba(128, 128, 128, 0.08))); }
.rc-matrix-table tbody tr:hover td.hbu-td-pref { background: color-mix(in srgb, #0d9488 8%, var(--surface-hover, rgba(128, 128, 128, 0.08))); }
.rc-matrix-table tbody tr.is-selected td.hbu-sticky-chk,
.rc-matrix-table tbody tr.is-selected td.hbu-sticky-dev {
  background: color-mix(in srgb, var(--primary-color, #3f51b5) 6%, var(--surface-card, #ffffff));
}
.rc-matrix-table tbody tr:hover td.hbu-sticky-chk,
.rc-matrix-table tbody tr:hover td.hbu-sticky-dev {
  background: color-mix(in srgb, var(--text-color, #808080) 8%, var(--surface-card, #ffffff));
}

.hbu-dev-row-inner { display: flex; align-items: center; justify-content: space-between; gap: 0.5rem; width: 100%; }
.hbu-dev-title-wrap { display: inline-flex; align-items: center; gap: 0.375rem; min-width: 0; max-width: 100%; }
.hbu-dev-name { font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; min-width: 0; flex: 1 1 auto; }
.hbu-pwr-ico { width: 1.05rem; text-align: center; flex-shrink: 0; font-size: 0.875rem; line-height: 1; }
.hbu-pwr-ico.is-mains { color: var(--text-color-secondary, var(--text-secondary)); opacity: 0.78; }
.hbu-pwr-ico.is-battery { color: #0d9488; }
[data-theme="dark"] .hbu-pwr-ico.is-battery, [data-hubitat-theme="dark"] .hbu-pwr-ico.is-battery { color: #2dd4bf; }
.hbu-pwr-ico.is-low-bat { color: #dc2626 !important; }
[data-theme="dark"] .hbu-pwr-ico.is-low-bat, [data-hubitat-theme="dark"] .hbu-pwr-ico.is-low-bat { color: #f87171 !important; }

td.is-copyable { cursor: pointer; }
td.is-copyable:hover { outline: 1px dashed var(--primary-color, #3f51b5); outline-offset: -2px; }
td.is-unsupported { color: var(--text-color-secondary, var(--text-secondary)); opacity: 0.45; font-style: italic; }
td.is-verified { background: rgba(34, 197, 94, 0.2) !important; transition: background-color 0.5s ease; }

.hbu-cell-wrap { display: flex; align-items: center; justify-content: space-between; gap: 0.375rem; }
.hbu-bool-pill { display: inline-flex; align-items: center; justify-content: center; vertical-align: middle; padding: 0.25rem 0.75rem; border-radius: 999px; font-size: 0.875rem; font-weight: 600; line-height: 1.25; }
.hbu-bool-on { background: color-mix(in srgb, var(--green-500, #22c55e) 16%, transparent); color: var(--green-700, #15803d); }
[data-theme="dark"] .hbu-bool-on, [data-hubitat-theme="dark"] .hbu-bool-on { color: #4ade80; }
.hbu-bool-off { background: var(--surface-ground, rgba(128, 128, 128, 0.14)); color: var(--text-color-secondary, var(--text-secondary)); }

.rc-matrix-dialog-box { width: 100%; max-width: 640px; max-height: 85vh; }
.rc-matrix-dialog-box.is-review-modal { max-width: 820px; }
.rc-matrix-dialog-body { display: block !important; overflow-y: auto; width: 100%; }
.rc-matrix-dialog-body input.p-inputtext, .rc-matrix-dialog-body input.modal-cmd-arg {
  font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important;
  height: 2.75rem !important; min-height: 2.75rem !important; padding: 0.5rem 1rem !important; border-radius: 1.5rem !important;
  box-sizing: border-box !important;
}
.rc-matrix-dialog-body .p-dropdown.w-full {
  height: 2.75rem !important; min-height: 2.75rem !important; border-radius: 1.5rem !important;
}
.rc-matrix-dialog-body .p-dropdown.w-full .p-dropdown-label {
  padding: 0 0.25rem 0 1rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important;
}
.hbu-review-table-wrap { max-height: 52vh; overflow-y: auto; border: 1px solid var(--surface-border, var(--border-color)); border-radius: var(--border-radius, 0.5rem); }
.hbu-review-table { width: 100%; border-collapse: collapse; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; text-align: left; }
.hbu-review-table th {
  position: sticky; top: 0; z-index: 4; background: var(--th-sticky-bg) !important;
  color: var(--text-color, var(--text-primary)); font-size: 0.875rem; font-weight: 600; padding: 0.75rem 1rem;
  border-top: none !important; border-left: none !important; border-right: none !important;
  border-bottom: 1px solid var(--surface-border, var(--border-color)); white-space: nowrap;
}
.hbu-review-table td {
  padding: 0.75rem 1rem; border-top: none !important; border-left: none !important; border-right: none !important;
  border-bottom: 1px solid var(--surface-border, var(--border-color)); vertical-align: middle;
}
.hbu-review-table tbody tr:last-child td { border-bottom: none; }
.hbu-review-table tbody tr.is-active-row td { background: color-mix(in srgb, var(--primary-color, #3f51b5) 8%, var(--surface-card, #ffffff)); }
.hbu-review-change-chip {
  display: inline-flex; align-items: center; flex-wrap: wrap; vertical-align: middle; gap: 0.25rem;
  font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; line-height: 1.25;
  padding: 0.25rem 0.75rem; border-radius: 999px; border: 1px solid var(--surface-border, var(--border-color));
  background: var(--surface-ground, rgba(128, 128, 128, 0.08)); margin: 0.125rem 0.375rem 0.125rem 0; white-space: normal;
}
.hbu-review-change-chip.is-attr { border-color: rgba(37, 99, 235, 0.35); background: rgba(37, 99, 235, 0.07); }
.hbu-review-change-chip.is-pref { border-color: rgba(13, 148, 136, 0.35); background: rgba(13, 148, 136, 0.08); }
.hbu-review-progress-track { width: 100%; height: 6px; border-radius: 999px; background: var(--surface-border, rgba(128, 128, 128, 0.2)); overflow: hidden; }
.hbu-review-progress-bar { height: 100%; width: 0%; background: var(--primary-color, #3f51b5); transition: width 0.18s ease; }
.rc-status-running { border-color: color-mix(in srgb, var(--primary-color, #3f51b5) 45%, transparent) !important; background: color-mix(in srgb, var(--primary-color, #3f51b5) 12%, transparent) !important; color: var(--primary-color, #3f51b5) !important; font-weight: 600 !important; }
.rc-status-done { border-color: rgba(22, 163, 74, 0.4) !important; background: rgba(22, 163, 74, 0.12) !important; color: #15803d !important; font-weight: 600 !important; }
[data-theme="dark"] .rc-status-done, [data-hubitat-theme="dark"] .rc-status-done { color: #4ade80 !important; }
.rc-status-err { border-color: rgba(220, 38, 38, 0.45) !important; background: rgba(220, 38, 38, 0.12) !important; color: #dc2626 !important; font-weight: 600 !important; }
[data-theme="dark"] .rc-status-err, [data-hubitat-theme="dark"] .rc-status-err { color: #f87171 !important; }
.hbu-inline-notice-err { color: #dc2626 !important; font-weight: 600; }
[data-theme="dark"] .hbu-inline-notice-err, [data-hubitat-theme="dark"] .hbu-inline-notice-err { color: #f87171 !important; }
.hbu-text-success { color: #15803d; font-weight: 600; }
[data-theme="dark"] .hbu-text-success, [data-hubitat-theme="dark"] .hbu-text-success { color: #4ade80; }
'''
}
