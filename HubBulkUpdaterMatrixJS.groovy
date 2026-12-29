library(
    name: "HubBulkUpdaterMatrixJS",
    namespace: "rcHubBulkUpdater",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Main-Page Embedded UI2 Device Matrix State, Driver/Device Sync, Filtering, Power Icons, and Table Renderer JS for Hub Bulk Updater."
)

// ============================================================================
// MAIN-PAGE DASHBOARD & EMBEDDED UI2 MATRIX CORE CONTROLLER BUNDLE
// ============================================================================

String getParentDashboardBundleJs() {
    return getCachedStaticString("parentDashboardBundleJs") {
        StringBuilder b = new StringBuilder(114688)
        b.append("(function(){\n")
        b.append(getSharedJsPrelude())
        b.append("\nwindow._rcMountBulkUpdaterMain_${STATIC_BUNDLE_VERSION}=function(BOOT){\n")
        b.append(getMatrixCoreControllerJs())
        b.append("\n")
        b.append(getMatrixActionsControllerJs())
        b.append("\n};\n})();")
        return b.toString()
    }
}

String getMatrixCoreControllerJs() {
    return '''
  BOOT = BOOT || {};
  var staleBkMain = document.getElementById("rcBackToParentWrap");
  if (staleBkMain && staleBkMain.parentNode) staleBkMain.parentNode.removeChild(staleBkMain);
  var state = {
    devices: [],
    deviceById: {},
    schema: { attributeColumns: [], preferenceColumns: [] },
    filtersMeta: { rooms: [], drivers: [], protocols: [], capabilities: [] },
    hubRooms: [],
    hubDefaultStates: {},
    hubDeviceAttrs: {},
    syncedDriverVersions: {},
    isSyncingDrivers: false,
    defaultPacingMs: 75,
    undoHistory: [],
    filters: {
      search: "",
      fieldView: "attrs",
      selectedOnly: false,
      category: "",
      room: "",
      defaultState: "",
      capability: "",
      driver: "",
      protocol: "",
      colFilters: {}
    },
    sortCol: "id:device",
    sortDir: 1,
    roSortCol: "device",
    roSortDir: 1,
    showRareColumns: false,
    modalBusyLock: false,
    selectedIds: {},
    hasInitializedSelection: false,
    lastClickedId: "",
    bulkDraft: { room: "", defaultState: "", attributes: {}, preferences: {} },
    isUpdatingBulk: false,
    bulkBtnStatusText: "",
    verifiedCells: {}
  };

  function byAlpha(a, b) {
    return String(a || "").localeCompare(String(b || ""), "da", { numeric: true, sensitivity: "base" });
  }

  function esc(s) { return escapeHtml(s); }
  function el(id) { return document.getElementById(id); }

  function renderPowerIconHtml(d) {
    var isBat = Boolean(d && d.powerSource === "battery");
    var hasPct = (d && d.batteryPct !== null && d.batteryPct !== undefined && d.batteryPct !== "" && !isNaN(Number(d.batteryPct)));
    var pct = hasPct ? Math.round(Number(d.batteryPct)) : null;
    if (isBat) {
      var isLow = (pct !== null && pct <= 20);
      var icn = isLow ? "fa-battery-quarter" : "fa-battery-three-quarters";
      var lowCls = isLow ? " is-low-bat" : "";
      var tip = (pct !== null) ? ("Battery powered (" + pct + "%)") : "Battery powered";
      return '<i class="fa-regular ' + icn + ' hbu-pwr-ico is-battery' + lowCls + '" title="' + esc(tip) + '" aria-label="' + esc(tip) + '"></i>';
    }
    return '<i class="fa-regular fa-plug hbu-pwr-ico is-mains" title="Mains powered" aria-label="Mains powered"></i>';
  }

  var DEFAULT_DRAFT_HINT = "Only Room, Default State, attributes & preferences with a value will be updated";
  var inlineNoticeTimer = null;
  var activeInlineNotice = null;

  function renderDraftSummaryCellContent() {
    var cell = el("bulkDraftSummaryCell");
    if (!cell) return;
    if (activeInlineNotice && activeInlineNotice.msg) {
      cell.textContent = activeInlineNotice.msg;
      cell.classList.toggle("hbu-inline-notice-err", Boolean(activeInlineNotice.isError));
    } else {
      cell.textContent = DEFAULT_DRAFT_HINT;
      cell.classList.remove("hbu-inline-notice-err");
    }
  }

  function showInlineNotice(msg, isError) {
    if (inlineNoticeTimer) clearTimeout(inlineNoticeTimer);
    activeInlineNotice = { msg: String(msg || ""), isError: Boolean(isError) };
    renderDraftSummaryCellContent();
    inlineNoticeTimer = setTimeout(function() {
      activeInlineNotice = null;
      renderDraftSummaryCellContent();
    }, 3600);
  }

  function flashButtonStatus(btnEl, iconEl, labelEl, tempLabel, tempIcon, restoreLabel, restoreIcon, durationMs) {
    if (!btnEl) return;
    if (btnEl._hbuFlashTimer) clearTimeout(btnEl._hbuFlashTimer);
    if (labelEl) labelEl.textContent = tempLabel;
    if (iconEl && tempIcon) iconEl.className = "p-button-icon p-button-icon-left fa-regular " + tempIcon;
    btnEl._hbuFlashTimer = setTimeout(function() {
      if (labelEl) labelEl.textContent = restoreLabel;
      if (iconEl && restoreIcon) iconEl.className = "p-button-icon p-button-icon-left fa-regular " + restoreIcon;
    }, durationMs || 1600);
  }

  function openNativeConfigPage() {
    var anchors = document.querySelectorAll('a[href*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn), button[data-page="configPage"], [name*="toConfigPage"]');
    for (var i = 0; i < anchors.length; i++) {
      if (anchors[i] && typeof anchors[i].click === "function") {
        anchors[i].click();
        return;
      }
    }
    if (BOOT.appId) {
      window.location.href = "/installedapp/configure/" + BOOT.appId + "/configPage";
    }
  }

  function buildApiUrl(path) {
    var sep = path.indexOf("?") >= 0 ? "&" : "?";
    return (BOOT.apiBase || ("/apps/api/" + BOOT.appId)) + path + sep + "access_token=" + encodeURIComponent(BOOT.accessToken || "");
  }

  function apiGet(path) {
    return fetch(buildApiUrl(path), { credentials: "same-origin", cache: "no-store" }).then(function(r) {
      if (!r.ok) throw new Error("HTTP " + r.status);
      return r.json();
    });
  }

  function apiPost(path, bodyObj) {
    var payload = {};
    if (bodyObj && typeof bodyObj === "object") {
      for (var k in bodyObj) {
        if (Object.prototype.hasOwnProperty.call(bodyObj, k)) payload[k] = bodyObj[k];
      }
    }
    if (BOOT.editorKey && !payload.editor_key) {
      payload.editor_key = BOOT.editorKey;
    }
    return fetch(buildApiUrl(path), {
      method: "POST",
      credentials: "same-origin",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    }).then(function(r) {
      return r.json().catch(function() { return { ok: false, error: "HTTP " + r.status }; }).then(function(data) {
        if (!r.ok || !data || data.ok === false) {
          throw new Error((data && data.error) ? data.error : ("HTTP " + r.status));
        }
        return data;
      });
    });
  }

  function isHubSessionRespValid(r, expectJson) {
    if (!r || !r.ok || (r.redirected && r.url && r.url.indexOf("/login") !== -1)) return false;
    if (expectJson !== false) {
      var ct = (r.headers && r.headers.get) ? String(r.headers.get("content-type") || "").toLowerCase() : "";
      if (ct.indexOf("text/html") !== -1 || (ct && ct.indexOf("json") === -1)) return false;
    }
    return true;
  }

  function fetchCapabilityDeviceIds(capName) {
    return fetch("/device/listJson?capability=" + encodeURIComponent(capName), { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return isHubSessionRespValid(r) ? r.json() : []; })
      .then(function(rows) {
        var ids = [];
        if (Array.isArray(rows)) {
          for (var i = 0; i < rows.length; i++) {
            var r = rows[i];
            var id = Array.isArray(r) ? String(r[0] || "").trim() : String((r && r.id) || "").trim();
            if (id) ids.push(id);
          }
        }
        ids.sort();
        return ids;
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Failed listing capability " + capName + ":", err && err.message ? err.message : err);
        return [];
      });
  }

  function seedInlineDeviceInputsAndCommit() {
    var catalog = Array.isArray(BOOT.seedPoolCatalog) ? BOOT.seedPoolCatalog : [];
    if (catalog.length === 0 || !BOOT.appId) return Promise.resolve(false);
    return Promise.all(catalog.map(function(cat) {
      return fetchCapabilityDeviceIds(cat.cap).then(function(ids) {
        var csv = ids.join(",");
        document.querySelectorAll('input[name="settings[' + cat.input + ']"]').forEach(function(h) {
          h.disabled = false;
          h.removeAttribute("disabled");
          h.value = csv;
          h.setAttribute("value", csv);
          try {
            h.dispatchEvent(new Event("input", { bubbles: true }));
            h.dispatchEvent(new Event("change", { bubbles: true }));
          } catch (e) {}
        });
        var sel = document.querySelector('select[name="settings[' + cat.input + ']"], select[name="' + cat.input + '"]');
        if (sel && sel.options) {
          var want = {};
          ids.forEach(function(id) { want[id] = true; });
          for (var i = 0; i < sel.options.length; i++) {
            sel.options[i].selected = Boolean(want[String(sel.options[i].value || "").trim()]);
          }
          try { sel.dispatchEvent(new Event("change", { bubbles: true })); } catch (e2) {}
        }
      });
    })).then(function() {
      var flagIn = document.querySelector('input[name="settings[devicePoolConfiguredFlag]"]');
      if (flagIn) { flagIn.value = "true"; if (flagIn.type === "checkbox") flagIn.checked = true; }
      return window.commitHubitatAppFormNow ? window.commitHubitatAppFormNow(BOOT.appId) : false;
    });
  }

  function syncBackgroundDevicePoolViaHiddenPage() {
    var catalog = Array.isArray(BOOT.seedPoolCatalog) ? BOOT.seedPoolCatalog : [];
    if (catalog.length === 0 || !BOOT.appId) return Promise.resolve(false);
    var basePath = "/installedapp/configure/" + BOOT.appId + "/mainPage?syncDevices=1";
    return fetch(basePath, { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return isHubSessionRespValid(r, false) ? r.text() : ""; })
      .then(function(html) {
        if (!html || html.indexOf('action="/login"') >= 0) return false;
        var doc = new DOMParser().parseFromString(html, "text/html");
        var form = doc.querySelector('form[action*="/installedapp/"]') || doc.getElementById("formApp") || doc.querySelector("form");
        if (!form) return false;
        var bodyParams = new URLSearchParams();
        new FormData(form).forEach(function(val, key) {
          if (typeof val === "string") bodyParams.append(key, val);
        });
        return Promise.all(catalog.map(function(cat) {
          return fetchCapabilityDeviceIds(cat.cap).then(function(ids) {
            bodyParams.delete("settings[" + cat.input + "]");
            ids.forEach(function(id) { bodyParams.append("settings[" + cat.input + "]", id); });
          });
        })).then(function() {
          bodyParams.set("settings[devicePoolConfiguredFlag]", "true");
          bodyParams.set("id", String(BOOT.appId));
          bodyParams.set("formAction", "update");
          if (!bodyParams.get("_action_update")) bodyParams.set("_action_update", "Done");
          return fetch("/installedapp/update/json", {
            method: "POST",
            credentials: "same-origin",
            headers: { "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8", "X-Requested-With": "XMLHttpRequest" },
            body: bodyParams.toString()
          }).then(function(resp) { return isHubSessionRespValid(resp); });
        });
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Background device pool sync failed:", err && err.message ? err.message : err);
        return false;
      });
  }

  function checkAndAutoAuthorizeMissingDevices() {
    Promise.all([
      fetchCapabilityDeviceIds("capability.*"),
      fetchCapabilityDeviceIds("capability.actuator"),
      fetchCapabilityDeviceIds("capability.sensor")
    ]).then(function(lists) {
      var uniqMap = {};
      var missingIds = [];
      for (var i = 0; i < lists.length; i++) {
        var arr = lists[i];
        for (var j = 0; j < arr.length; j++) {
          var id = arr[j];
          if (!uniqMap[id]) {
            uniqMap[id] = true;
            if (!state.deviceById[id]) missingIds.push(id);
          }
        }
      }
      if (missingIds.length > 0) {
        missingIds.sort();
        var syncKey = "hbu_pool_sync_" + (BOOT.appId || "") + "_" + missingIds.join(",");
        try {
          if (window.sessionStorage && window.sessionStorage.getItem(syncKey) === "1") return;
          if (window.sessionStorage) window.sessionStorage.setItem(syncKey, "1");
        } catch (ignoreErr) {}
        var syncFn = BOOT.inlinePoolSync ? seedInlineDeviceInputsAndCommit : syncBackgroundDevicePoolViaHiddenPage;
        syncFn().then(function(ok) {
          if (ok) reloadBootstrapData(false).then(syncLocalHubDriverSchemas);
        });
      }
    });
  }

''' + "\n" + '''
  function stripHtmlTagsClean(raw) {
    if (raw === null || raw === undefined) return "";
    return String(raw).replace(/<[^>]+>/g, " ").replace(/\\s+/g, " ").trim();
  }

  function parseCustomDriverSettersFromGroovy(srcText, customCmdNames) {
    var out = {};
    if (!srcText || !Array.isArray(customCmdNames) || customCmdNames.length === 0) return out;
    var declaredAttrs = {};
    var attrRe = /(?:^|[\\s;])attribute[ \\t]+["']([A-Za-z][A-Za-z0-9_]*)["']/g;
    var am;
    while ((am = attrRe.exec(srcText)) !== null) {
      declaredAttrs[am[1]] = true;
    }
    var attrKeys = Object.keys(declaredAttrs);
    if (attrKeys.length === 0) return out;

    for (var i = 0; i < customCmdNames.length; i++) {
      var cmdName = customCmdNames[i];
      if (!cmdName || /^[A-Za-z][A-Za-z0-9_]*$/.test(cmdName) === false) continue;
      var fnIdx = srcText.indexOf(" " + cmdName + "(");
      if (fnIdx < 0) fnIdx = srcText.indexOf("\\t" + cmdName + "(");
      if (fnIdx < 0) continue;
      var snippet = srcText.substring(fnIdx, Math.min(srcText.length, fnIdx + 2400));
      for (var a = 0; a < attrKeys.length; a++) {
        var ak = attrKeys[a];
        if (out[ak]) continue;
        var capSet = "set" + ak.charAt(0).toUpperCase() + ak.substring(1);
        if (cmdName === capSet) continue;
        if (snippet.indexOf('name: "' + ak + '"') >= 0 ||
            snippet.indexOf("name: '" + ak + "'") >= 0 ||
            snippet.indexOf('name:"' + ak + '"') >= 0 ||
            snippet.indexOf("name:'" + ak + "'") >= 0) {
          out[ak] = cmdName;
        }
      }
    }
    return out;
  }

  function detectDynamicDriverPreferencesInGroovy(srcText) {
    if (!srcText) return false;
    var pIdx = srcText.indexOf("preferences");
    if (pIdx < 0) return false;
    var snippet = srcText.substring(pIdx, Math.min(srcText.length, pIdx + 6500));
    if (/(?:\\bif\\s*\\(|\\bswitch\\s*\\(|\\bfor\\s*\\(|\\.each\\s*\\{|\\bconfigParams\\b|\\bgetParam|\\bdeviceModel\\b|\\bgetDataValue\\s*\\()/i.test(snippet)) {
      return true;
    }
    return false;
  }

  function buildPrefSignatureDigest(prefs) {
    if (!Array.isArray(prefs) || prefs.length === 0) return "";
    var items = [];
    for (var i = 0; i < prefs.length; i++) {
      var p = prefs[i];
      if (!p || !p.key) continue;
      items.push(p.key + ":" + (p.type || "") + ":" + (p.title || "") + ":" + (p.range || "") + ":" + (Array.isArray(p.options) ? p.options.length : 0));
    }
    items.sort();
    return items.join("|");
  }

  function introspectSingleDriverViaHub(sampleDev, catRec, verTag, codeCacheMap) {
    var fullJsonPromise = fetch("/device/fullJson/" + encodeURIComponent(sampleDev.id), { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return isHubSessionRespValid(r) ? r.json() : null; })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Failed fetching /device/fullJson/" + sampleDev.id + ":", err && err.message ? err.message : err);
        return null;
      });

    var codePromise = Promise.resolve(null);
    if (catRec && catRec.type === "usr" && catRec.id) {
      var cidKey = String(catRec.id);
      if (codeCacheMap && codeCacheMap[cidKey]) {
        codePromise = codeCacheMap[cidKey];
      } else {
        codePromise = fetch("/driver/ajax/code?id=" + encodeURIComponent(catRec.id), { credentials: "same-origin", cache: "no-store" })
          .then(function(r) { return isHubSessionRespValid(r) ? r.json() : null; })
          .catch(function(err) {
            if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Failed fetching /driver/ajax/code for #" + catRec.id + ":", err && err.message ? err.message : err);
            return null;
          });
        if (codeCacheMap) codeCacheMap[cidKey] = codePromise;
      }
    }

    return Promise.all([fullJsonPromise, codePromise]).then(function(pair) {
      var fj = pair[0];
      var codeObj = pair[1];
      if (!fj) return null;

      var prefs = [];
      var rawSettings = Array.isArray(fj.settings) ? fj.settings : [];
      for (var i = 0; i < rawSettings.length; i++) {
        var s = rawSettings[i];
        if (!s || !s.name) continue;
        var pType = String(s.type || "text").toLowerCase();
        if (pType === "hidden" || pType === "password" || s.multiple === true) continue;
        var pKey = String(s.name).trim();
        if (!pKey || /^[A-Za-z][A-Za-z0-9_]{0,63}$/.test(pKey) === false) continue;

        var opts = [];
        if (pType === "enum" && s.options) {
          if (Array.isArray(s.options)) {
            for (var oi = 0; oi < s.options.length; oi++) {
              var item = s.options[oi];
              if (item === null || item === undefined) continue;
              if (typeof item === "object") {
                if (item.value !== undefined) {
                  opts.push({ value: String(item.value), label: stripHtmlTagsClean(item.label !== undefined ? item.label : item.value) });
                } else {
                  var iks = Object.keys(item);
                  if (iks.length > 0) opts.push({ value: String(iks[0]), label: stripHtmlTagsClean(item[iks[0]]) });
                }
              } else {
                opts.push({ value: String(item), label: stripHtmlTagsClean(item) });
              }
            }
          } else if (typeof s.options === "object") {
            var okList = Object.keys(s.options);
            for (var okIdx = 0; okIdx < okList.length; okIdx++) {
              var ov = okList[okIdx];
              opts.push({ value: String(ov), label: stripHtmlTagsClean(s.options[ov]) || String(ov) });
            }
          }
          opts.sort(function(a, b) { return byAlpha(a.label, b.label); });
        }

        prefs.push({
          key: pKey,
          type: pType,
          title: stripHtmlTagsClean(s.title || pKey) || pKey,
          range: s.range ? String(s.range).trim() : "",
          options: opts
        });
      }

      var customCmdNames = [];
      if (Array.isArray(fj.commands)) {
        for (var ci = 0; ci < fj.commands.length; ci++) {
          var fc = fj.commands[ci];
          if (fc && fc.capability === false && fc.name && Array.isArray(fc.parameters) && fc.parameters.length >= 1) {
            customCmdNames.push(String(fc.name));
          }
        }
      }
      var srcStr = (codeObj && codeObj.source) ? String(codeObj.source) : "";
      var customSetters = srcStr
        ? parseCustomDriverSettersFromGroovy(srcStr, customCmdNames)
        : {};
      var isDyn = srcStr ? detectDynamicDriverPreferencesInGroovy(srcStr) : false;
      var devVerNum = (fj.device && fj.device.version !== undefined && fj.device.version !== null) ? String(fj.device.version) : "1";

      return {
        version: verTag,
        deviceVersion: devVerNum,
        isDynamic: isDyn,
        preferences: prefs,
        customSetters: customSetters
      };
    });
  }

  function syncLocalHubDriverSchemas() {
    if (state.isSyncingDrivers || state.devices.length === 0) return Promise.resolve(false);
    var sampleByVariantKey = {};
    var variantsPerDriver = {};
    var devicesByDriverKey = {};
    for (var i = 0; i < state.devices.length; i++) {
      var d = state.devices[i];
      var dk = d.driverKey || ((d.driverId || "") + ":" + (d.driver || ""));
      if (!dk) continue;
      var vk = d.variantKey || (dk + "::std");
      if (!sampleByVariantKey[vk]) {
        sampleByVariantKey[vk] = { variantKey: vk, driverKey: dk, sampleDev: d };
        variantsPerDriver[dk] = (variantsPerDriver[dk] || 0) + 1;
      }
      if (!devicesByDriverKey[dk]) devicesByDriverKey[dk] = [];
      devicesByDriverKey[dk].push(d);
    }
    var variantKeys = Object.keys(sampleByVariantKey);
    if (variantKeys.length === 0) return Promise.resolve(false);

    state.isSyncingDrivers = true;
    var codeCacheMap = {};
    return fetch("/driver/list/data", { credentials: "same-origin", cache: "no-store" })
      .then(function(r) { return isHubSessionRespValid(r) ? r.json() : []; })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Failed fetching /driver/list/data:", err && err.message ? err.message : err);
        return [];
      })
      .then(function(driverRows) {
        var catById = {};
        if (Array.isArray(driverRows)) {
          for (var j = 0; j < driverRows.length; j++) {
            var dr = driverRows[j];
            if (dr && dr.id !== undefined && dr.id !== null) {
              catById[String(dr.id)] = dr;
            }
          }
        }

        var pending = [];
        for (var k = 0; k < variantKeys.length; k++) {
          var vk = variantKeys[k];
          var entry = sampleByVariantKey[vk];
          var sampleDev = entry.sampleDev;
          var catRec = sampleDev.driverId ? catById[String(sampleDev.driverId)] : null;
          var verTag = (catRec ? ((catRec.type || "sys") + ":v" + (catRec.version || 1)) : "sys:v1") + ":r3";
          if (state.syncedDriverVersions && state.syncedDriverVersions[vk] === verTag) continue;
          pending.push({ variantKey: vk, driverKey: entry.driverKey, sampleDev: sampleDev, catRec: catRec, verTag: verTag });
        }

        if (pending.length === 0) return false;
        var pill = el("driverSyncStatusPill");
        if (pill) {
          pill.style.display = "inline-flex";
          var sp = pill.querySelector("span");
          if (sp) sp.textContent = "Discovering preferences across " + pending.length + " driver variant(s)...";
        }

        var discoveredMap = {};
        var variantDigestMap = {};
        var dynamicDriverTasks = [];
        var discoveredCnt = 0;
        var nextIdx = 0;
        var workerCnt = Math.min(5, pending.length);
        var workers = [];
        function runIntrospectWorker() {
          if (nextIdx >= pending.length) return Promise.resolve();
          var task = pending[nextIdx++];
          return introspectSingleDriverViaHub(task.sampleDev, task.catRec, task.verTag, codeCacheMap).then(function(res) {
            if (res) {
              discoveredMap[task.variantKey] = res;
              if (!discoveredMap[task.driverKey] && (!state.syncedDriverVersions || state.syncedDriverVersions[task.driverKey] !== task.verTag)) {
                discoveredMap[task.driverKey] = res;
              }
              variantDigestMap[task.variantKey] = buildPrefSignatureDigest(res.preferences);
              discoveredCnt++;
              if (res.isDynamic || (variantsPerDriver[task.driverKey] || 0) > 1) {
                var peers = devicesByDriverKey[task.driverKey] || [];
                for (var pi = 0; pi < peers.length; pi++) {
                  var pd = peers[pi];
                  var pVk = pd.variantKey || (task.driverKey + "::std");
                  if (pVk !== task.variantKey || pd.id === task.sampleDev.id) continue;
                  var devSyncKey = "dev:" + pd.id;
                  if (state.syncedDriverVersions && state.syncedDriverVersions[devSyncKey] === task.verTag) continue;
                  if (dynamicDriverTasks.length < 50) {
                    dynamicDriverTasks.push({ devSyncKey: devSyncKey, variantKey: pVk, sampleDev: pd, catRec: task.catRec, verTag: task.verTag });
                  }
                }
              }
            }
          }).then(runIntrospectWorker);
        }
        for (var w = 0; w < workerCnt; w++) {
          workers.push(runIntrospectWorker());
        }
        return Promise.all(workers).then(function() {
          if (dynamicDriverTasks.length === 0) return null;
          var dIdx = 0;
          var dWorkers = [];
          var dWorkerCnt = Math.min(4, dynamicDriverTasks.length);
          function runDynDevWorker() {
            if (dIdx >= dynamicDriverTasks.length) return Promise.resolve();
            var dt = dynamicDriverTasks[dIdx++];
            return introspectSingleDriverViaHub(dt.sampleDev, dt.catRec, dt.verTag, codeCacheMap).then(function(dRes) {
              if (dRes) {
                var dSig = buildPrefSignatureDigest(dRes.preferences);
                if (dSig !== variantDigestMap[dt.variantKey]) {
                  discoveredMap[dt.devSyncKey] = {
                    version: dt.verTag,
                    isDynamic: true,
                    preferences: dRes.preferences,
                    customSetters: {}
                  };
                  discoveredCnt++;
                }
              }
            }).then(runDynDevWorker);
          }
          for (var dw = 0; dw < dWorkerCnt; dw++) dWorkers.push(runDynDevWorker());
          return Promise.all(dWorkers);
        }).then(function() {
          if (discoveredCnt === 0) return false;
          return apiPost("/api/drivers/syncSchemas", { schemas: discoveredMap }).then(function() {
            return reloadBootstrapData(false);
          });
        });
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Background driver schema sync failed:", err && err.message ? err.message : err);
        return false;
      })
      .finally(function() {
        state.isSyncingDrivers = false;
        var pill = el("driverSyncStatusPill");
        if (pill) pill.style.display = "none";
      });
  }
''' + "\n" + '''
  function matchesCategory(dev, cat) {
    if (!cat) return true;
    if (cat === "cat:battery") return dev.powerSource === "battery";
    if (cat === "cat:mains") return dev.powerSource !== "battery";
    var caps = dev.capabilities || [];
    var has = function(c) { return caps.indexOf(c) >= 0; };
    if (cat === "cat:bulbs") return has("ColorTemperature") || has("ColorControl") || has("Light");
    if (cat === "cat:dimmers") return has("SwitchLevel");
    if (cat === "cat:switches") return has("Switch") || has("Outlet");
    if (cat === "cat:thermostats") return has("Thermostat") || has("ThermostatHeatingSetpoint") || has("ThermostatCoolingSetpoint");
    if (cat === "cat:shades") return has("WindowShade");
    if (cat === "cat:locks") return has("Lock");
    if (cat === "cat:fans") return has("FanControl");
    if (cat === "cat:sensors") return has("Sensor") || has("Battery");
    return true;
  }
''' + "\n" + '''
  function getSortValueForRow(d, sortCol) {
    if (!sortCol || sortCol === "id:device") return d.displayName || "";
    if (sortCol === "id:room") return d.room || "Unassigned";
    if (sortCol === "id:defaultState") return d.defaultCurrentState || "";
    if (sortCol === "id:driver") return d.driver || "";
    if (sortCol === "id:protocol") return d.protocol || "";
    if (sortCol.indexOf("attr:") === 0) {
      var ak = sortCol.substring(5);
      return (d.attributes && d.attributes[ak]) ? d.attributes[ak].value : null;
    }
    if (sortCol.indexOf("pref:") === 0) {
      var pk = sortCol.substring(5);
      return (d.preferences && d.preferences[pk]) ? d.preferences[pk].value : null;
    }
    return d.displayName || "";
  }

  function isEmptyVal(v) {
    return v === null || v === undefined || String(v).trim() === "";
  }

  function hasEditableAttributes(d) {
    if (!d || !d.attributes) return false;
    for (var ak in d.attributes) {
      if (Object.prototype.hasOwnProperty.call(d.attributes, ak) && d.attributes[ak] && d.attributes[ak].writable) {
        return true;
      }
    }
    return false;
  }

  function hasDriverPreferences(d) {
    return Boolean(d && d.preferences && Object.keys(d.preferences).length > 0);
  }

  function isEditableDevice(d) {
    return hasEditableAttributes(d) || hasDriverPreferences(d);
  }

  function matchesFieldView(d, fv) {
    if (fv === "rooms") return true;
    if (fv === "prefs") return hasDriverPreferences(d);
    if (fv === "both") return isEditableDevice(d);
    return hasEditableAttributes(d);
  }

  function getReadOnlyDevices() {
    var out = [];
    for (var i = 0; i < state.devices.length; i++) {
      if (!isEditableDevice(state.devices[i])) out.push(state.devices[i]);
    }
    var rCol = state.roSortCol || "device";
    var rDir = state.roSortDir === -1 ? -1 : 1;
    out.sort(function(a, b) {
      var va = rCol === "room" ? (a.room || "Unassigned") : (rCol === "defaultState" ? (a.defaultCurrentState || "") : (rCol === "driver" ? (a.driver || "") : (rCol === "protocol" ? (a.protocol || "") : (a.displayName || ""))));
      var vb = rCol === "room" ? (b.room || "Unassigned") : (rCol === "defaultState" ? (b.defaultCurrentState || "") : (rCol === "driver" ? (b.driver || "") : (rCol === "protocol" ? (b.protocol || "") : (b.displayName || ""))));
      if (!va && !vb) return byAlpha(a.displayName, b.displayName);
      if (!va) return 1;
      if (!vb) return -1;
      var cmp = byAlpha(va, vb) * rDir;
      return cmp !== 0 ? cmp : byAlpha(a.displayName, b.displayName);
    });
    return out;
  }

  var CATEGORY_FILTER_OPTIONS = [
    { value: "cat:battery", label: "Battery Powered" },
    { value: "cat:bulbs", label: "Bulbs & Color Lights" },
    { value: "cat:dimmers", label: "Dimmers & Levels" },
    { value: "cat:fans", label: "Fans" },
    { value: "cat:locks", label: "Locks" },
    { value: "cat:mains", label: "Mains Powered" },
    { value: "cat:sensors", label: "Sensors & Battery" },
    { value: "cat:switches", label: "Switches & Outlets" },
    { value: "cat:thermostats", label: "Thermostats & TRVs" },
    { value: "cat:shades", label: "Window Shades & Blinds" }
  ];

  function hasAnyMetaFilter() {
    var f = state.filters || {};
    return Boolean(f.search || f.selectedOnly || f.category || f.room || f.defaultState || f.capability || f.driver || f.protocol);
  }

  function hasAnyActiveFilter() {
    if (hasAnyMetaFilter()) return true;
    var f = state.filters || {};
    var cf = f.colFilters || {};
    for (var k in cf) {
      if (Object.prototype.hasOwnProperty.call(cf, k) && !isEmptyVal(cf[k])) return true;
    }
    return false;
  }

  function deviceMatchesMetaFilters(d) {
    var q = (state.filters.search || "").trim().toLowerCase();
    var cat = state.filters.category || "";
    var rm = state.filters.room || "";
    var defSt = state.filters.defaultState || "";
    var cap = state.filters.capability || "";
    var drv = state.filters.driver || "";
    var proto = state.filters.protocol || "";
    var fvNow = state.filters.fieldView || "attrs";
    if (state.filters.selectedOnly && !state.selectedIds[d.id]) return false;
    if (cat && !matchesCategory(d, cat)) return false;
    if (rm && (d.room || "Unassigned") !== rm) return false;
    if (defSt && fvNow === "rooms") {
      var curDs = String(d.defaultCurrentState || "").trim();
      if (defSt === "__UNSET__" && curDs !== "") return false;
      if (defSt === "__SET__" && curDs === "") return false;
      if (defSt !== "__UNSET__" && defSt !== "__SET__" && curDs.toLowerCase() !== defSt.toLowerCase()) return false;
    }
    if (drv && d.driver !== drv) return false;
    if (proto && d.protocol !== proto) return false;
    if (cap && (!d.capabilities || d.capabilities.indexOf(cap) < 0)) return false;
    if (q) {
      var hay = (d.displayName + " " + (d.label || "") + " " + (d.name || "") + " " + (d.room || "Unassigned") + " " + (d.defaultCurrentState || "") + " " + d.driver + " " + d.protocol + " " + (d.powerSource || "")).toLowerCase();
      if (hay.indexOf(q) < 0) return false;
    }
    return true;
  }

  function countHiddenMatchingDevicesInAllDevicesView() {
    var fv = (state.filters && state.filters.fieldView) || "attrs";
    if (fv === "rooms") return 0;
    var extra = 0;
    for (var i = 0; i < state.devices.length; i++) {
      var d = state.devices[i];
      if (matchesFieldView(d, fv)) continue;
      if (deviceMatchesMetaFilters(d)) extra++;
    }
    return extra;
  }

  function hasColFilterForColumn(kind, key) {
    var cf = (state.filters && state.filters.colFilters) || {};
    var tok = kind + ":" + key;
    return Boolean(Object.prototype.hasOwnProperty.call(cf, tok) && !isEmptyVal(cf[tok]));
  }

  function setColFilter(tok, rawVal) {
    if (!state.filters.colFilters) state.filters.colFilters = {};
    if (isEmptyVal(rawVal)) delete state.filters.colFilters[tok];
    else state.filters.colFilters[tok] = String(rawVal);
  }

  function matchesSingleColFilter(d, tok, rawExpr, prefOptLabelMap) {
    var expr = String(rawExpr || "").trim();
    if (!expr) return true;
    var supported = false;
    var rawVal = null;
    if (tok.indexOf("attr:") === 0) {
      var ak = tok.substring(5);
      var aRec = d.attributes && d.attributes[ak];
      supported = Boolean(aRec && aRec.writable);
      rawVal = supported ? aRec.value : null;
    } else if (tok.indexOf("pref:") === 0) {
      var pk = tok.substring(5);
      var pRec = d.preferences && d.preferences[pk];
      supported = Boolean(pRec);
      rawVal = supported ? pRec.value : null;
    }
    var hasVal = supported && !isEmptyVal(rawVal);
    if (expr === "__sup__" || expr === "*") return hasVal;
    if (expr === "__na__" || expr.toLowerCase() === "n/a") return !hasVal;
    if (!hasVal) return false;

    var valStr = String(rawVal).trim();
    if (expr.indexOf("==") === 0) {
      var exact = expr.substring(2).trim().toLowerCase();
      return valStr.toLowerCase() === exact;
    }

    var opLen = 0;
    var op = "";
    if (expr.indexOf(">=") === 0 || expr.indexOf("<=") === 0 || expr.indexOf("!=") === 0) {
      op = expr.substring(0, 2);
      opLen = 2;
    } else if (expr.charAt(0) === ">" || expr.charAt(0) === "<" || expr.charAt(0) === "=") {
      op = expr.charAt(0);
      opLen = 1;
    }
    if (opLen > 0) {
      var rhsStr = expr.substring(opLen).trim();
      if (!rhsStr) return true;
      var lhsNum = Number(valStr);
      var rhsNum = Number(rhsStr);
      if (!isNaN(lhsNum) && !isNaN(rhsNum)) {
        if (op === ">=") return lhsNum >= rhsNum;
        if (op === "<=") return lhsNum <= rhsNum;
        if (op === ">") return lhsNum > rhsNum;
        if (op === "<") return lhsNum < rhsNum;
        if (op === "!=") return Math.abs(lhsNum - rhsNum) >= 0.00001;
        if (op === "=") return Math.abs(lhsNum - rhsNum) < 0.00001;
      }
      if (op === "=") return valStr.toLowerCase() === rhsStr.toLowerCase();
      if (op === "!=") return valStr.toLowerCase() !== rhsStr.toLowerCase();
    }

    var needle = expr.toLowerCase();
    if (valStr.toLowerCase().indexOf(needle) >= 0) return true;
    if (prefOptLabelMap && Object.prototype.hasOwnProperty.call(prefOptLabelMap, valStr)) {
      if (String(prefOptLabelMap[valStr]).toLowerCase().indexOf(needle) >= 0) return true;
    }
    return false;
  }

  function getVisibleDevices() {
    var q = (state.filters.search || "").trim().toLowerCase();
    var fv = state.filters.fieldView || "attrs";
    var cat = state.filters.category || "";
    var rm = state.filters.room || "";
    var cap = state.filters.capability || "";
    var drv = state.filters.driver || "";
    var proto = state.filters.protocol || "";
    var colFlts = state.filters.colFilters || {};
    var activeColFltKeys = [];
    var prefLblMaps = {};
    for (var ck in colFlts) {
      if (!Object.prototype.hasOwnProperty.call(colFlts, ck) || isEmptyVal(colFlts[ck])) continue;
      if (fv === "rooms") continue;
      if (fv === "attrs" && ck.indexOf("pref:") === 0) continue;
      if (fv === "prefs" && ck.indexOf("attr:") === 0) continue;
      activeColFltKeys.push(ck);
      if (ck.indexOf("pref:") === 0 && state.schema && Array.isArray(state.schema.preferenceColumns)) {
        var pkName = ck.substring(5);
        for (var pm = 0; pm < state.schema.preferenceColumns.length; pm++) {
          if (state.schema.preferenceColumns[pm].key === pkName) {
            prefLblMaps[ck] = ensurePrefOptionLabelMap(state.schema.preferenceColumns[pm]);
            break;
          }
        }
      }
    }

    var matched = [];
    for (var i = 0; i < state.devices.length; i++) {
      var d = state.devices[i];
      if (!matchesFieldView(d, fv)) continue;
      if (!deviceMatchesMetaFilters(d)) continue;
      var passCols = true;
      for (var cfIdx = 0; cfIdx < activeColFltKeys.length; cfIdx++) {
        var cTok = activeColFltKeys[cfIdx];
        if (!matchesSingleColFilter(d, cTok, colFlts[cTok], prefLblMaps[cTok])) {
          passCols = false;
          break;
        }
      }
      if (!passCols) continue;
      matched.push(d);
    }

    var sCol = state.sortCol || "id:device";
    var sDir = state.sortDir === -1 ? -1 : 1;
    matched.sort(function(a, b) {
      var va = getSortValueForRow(a, sCol);
      var vb = getSortValueForRow(b, sCol);
      var ea = isEmptyVal(va);
      var eb = isEmptyVal(vb);
      if (ea && eb) return byAlpha(a.displayName, b.displayName);
      if (ea) return 1;
      if (eb) return -1;
      if (typeof va !== "boolean" && typeof vb !== "boolean") {
        var na = Number(va);
        var nb = Number(vb);
        if (!isNaN(na) && !isNaN(nb)) {
          if (na !== nb) return (na - nb) * sDir;
          return byAlpha(a.displayName, b.displayName);
        }
      }
      var cmp = byAlpha(String(va), String(vb)) * sDir;
      return cmp !== 0 ? cmp : byAlpha(a.displayName, b.displayName);
    });
    return matched;
  }

  function getSelectedDevicesInList(list) {
    var out = [];
    for (var i = 0; i < list.length; i++) {
      if (state.selectedIds[list[i].id]) out.push(list[i]);
    }
    return out;
  }

  function getAllSelectedDeviceIds() {
    var ids = [];
    for (var k in state.selectedIds) {
      if (state.selectedIds[k] && state.deviceById[k]) ids.push(k);
    }
    return ids;
  }

  function valuesEqual(a, b) {
    if (a === b) return true;
    if ((a === null || a === undefined || a === "") && (b === null || b === undefined || b === "")) return true;
    return String(a) === String(b);
  }

  function hasBulkDraftForColumn(kind, key) {
    if (kind === "room") return Boolean(state.bulkDraft && !isEmptyVal(state.bulkDraft.room));
    if (kind === "defaultState") return Boolean(state.bulkDraft && !isEmptyVal(state.bulkDraft.defaultState));
    var bucket = kind === "attr" ? state.bulkDraft.attributes : state.bulkDraft.preferences;
    return Boolean(bucket && Object.prototype.hasOwnProperty.call(bucket, key) && !isEmptyVal(bucket[key]));
  }

  function getNonEmptyBulkDraft() {
    var fv = (state.filters && state.filters.fieldView) || "attrs";
    var includeAttrs = (fv === "attrs" || fv === "both");
    var includePrefs = (fv === "prefs" || fv === "both");
    var includeDefState = (fv === "rooms");
    var roomVal = (state.bulkDraft && !isEmptyVal(state.bulkDraft.room)) ? String(state.bulkDraft.room).trim() : "";
    var defStateVal = (includeDefState && state.bulkDraft && !isEmptyVal(state.bulkDraft.defaultState)) ? String(state.bulkDraft.defaultState).trim() : "";
    var attrs = {};
    var prefs = {};
    var count = (roomVal ? 1 : 0) + (defStateVal ? 1 : 0);
    if (includeAttrs) {
      var srcA = (state.bulkDraft && state.bulkDraft.attributes) || {};
      for (var ak in srcA) {
        if (Object.prototype.hasOwnProperty.call(srcA, ak) && !isEmptyVal(srcA[ak])) {
          attrs[ak] = String(srcA[ak]).trim();
          count++;
        }
      }
    }
    if (includePrefs) {
      var srcP = (state.bulkDraft && state.bulkDraft.preferences) || {};
      for (var pk in srcP) {
        if (Object.prototype.hasOwnProperty.call(srcP, pk) && !isEmptyVal(srcP[pk])) {
          prefs[pk] = String(srcP[pk]).trim();
          count++;
        }
      }
    }
    return { room: roomVal, defaultState: defStateVal, attributes: attrs, preferences: prefs, count: count };
  }
''' + "\n" + '''
  function ensurePrefOptionLabelMap(pMeta) {
    if (!pMeta) return null;
    if (pMeta._optLabelMap) return pMeta._optLabelMap;
    if (!Array.isArray(pMeta.options) || pMeta.options.length === 0) return null;
    var m = {};
    for (var i = 0; i < pMeta.options.length; i++) {
      var o = pMeta.options[i];
      if (o && typeof o === "object" && o.value !== undefined) {
        m[String(o.value)] = String(o.label !== undefined ? o.label : o.value);
      } else if (o !== null && o !== undefined) {
        m[String(o)] = String(o);
      }
    }
    pMeta._optLabelMap = m;
    return m;
  }

  function getDefaultAttrUnit(attrKey) {
    if (attrKey === "colorTemperature") return "K";
    if (attrKey === "level" || attrKey === "hue" || attrKey === "saturation" || attrKey === "position" || attrKey === "volume" || attrKey === "battery" || attrKey === "humidity") return "%";
    return "";
  }

  function computeColumnStats(rows, kind, key, optLabelMap, colUnit) {
    var supportedCount = 0;
    var writableCount = 0;
    var distinct = [];
    var numMin = null;
    var numMax = null;
    var resolvedUnit = colUnit || "";

    for (var i = 0; i < rows.length; i++) {
      var d = rows[i];
      if (kind === "attr") {
        var rec = d.attributes && d.attributes[key];
        if (!rec) continue;
        supportedCount++;
        if (rec.writable) writableCount++;
        if (!resolvedUnit && rec.unit) resolvedUnit = String(rec.unit);
        var v = rec.value;
        if (v !== null && v !== undefined && v !== "") {
          var sv = String(v);
          if (distinct.indexOf(sv) < 0) distinct.push(sv);
          var nv = Number(v);
          if (!isNaN(nv)) {
            if (numMin === null || nv < numMin) numMin = nv;
            if (numMax === null || nv > numMax) numMax = nv;
          }
        }
      } else if (kind === "pref") {
        var prec = d.preferences && d.preferences[key];
        if (!prec) continue;
        supportedCount++;
        writableCount++;
        var pv = prec.value;
        if (pv !== null && pv !== undefined && pv !== "") {
          var rawS = String(pv);
          var dispS = (optLabelMap && Object.prototype.hasOwnProperty.call(optLabelMap, rawS)) ? optLabelMap[rawS] : rawS;
          if (distinct.indexOf(dispS) < 0) distinct.push(dispS);
          if (!optLabelMap) {
            var pnv = Number(pv);
            if (!isNaN(pnv)) {
              if (numMin === null || pnv < numMin) numMin = pnv;
              if (numMax === null || pnv > numMax) numMax = pnv;
            }
          }
        }
      }
    }

    var unitSuffix = resolvedUnit ? (" " + resolvedUnit) : "";
    var summary = "";
    if (supportedCount === 0) summary = "n/a";
    else if (distinct.length === 0) summary = "unset";
    else if (distinct.length === 1) {
      var singleTxt = distinct[0];
      var shortSingle = singleTxt.length > 22 ? (singleTxt.substring(0, 20) + "...") : singleTxt;
      var hasUnitAlready = resolvedUnit && shortSingle.slice(-resolvedUnit.length).toLowerCase() === resolvedUnit.toLowerCase();
      summary = "= " + shortSingle + (hasUnitAlready ? "" : unitSuffix);
    }
    else if (numMin !== null && numMax !== null && numMin !== numMax) summary = "Mixed: " + numMin + " - " + numMax + unitSuffix;
    else summary = "Mixed (" + distinct.length + " values)";

    return {
      supportedCount: supportedCount,
      writableCount: writableCount,
      distinctCount: distinct.length,
      unit: resolvedUnit,
      summary: summary
    };
  }

  function getActiveColumns(visibleRows) {
    var selectedVisible = getSelectedDevicesInList(visibleRows);
    var basisRows = selectedVisible.length >= 1 ? selectedVisible : visibleRows;
    var basisLen = basisRows.length;
    var collapseOutliers = basisLen > 5;
    var rareNames = [];

    var fv = (state.filters && state.filters.fieldView) || "attrs";
    var idCols = (fv === "rooms")
      ? [
          { kind: "id", key: "room", label: "Room" },
          { kind: "id", key: "defaultState", label: "Default State" },
          { kind: "id", key: "driver", label: "Driver" }
        ]
      : [
          { kind: "id", key: "room", label: "Room" },
          { kind: "id", key: "driver", label: "Driver" }
        ];

    var includeAttrs = (fv === "attrs" || fv === "both");
    var includePrefs = (fv === "prefs" || fv === "both");

    var attrCols = [];
    if (includeAttrs && state.schema && Array.isArray(state.schema.attributeColumns)) {
      for (var i = 0; i < state.schema.attributeColumns.length; i++) {
        var ac = state.schema.attributeColumns[i];
        if (!ac.writable) continue;
        var aStats = computeColumnStats(basisRows, "attr", ac.key, null, ac.unit || getDefaultAttrUnit(ac.key));
        var hasAKeep = hasBulkDraftForColumn("attr", ac.key) || hasColFilterForColumn("attr", ac.key);
        if (basisLen > 0 && aStats.writableCount === 0 && !hasAKeep) continue;
        var isARare = collapseOutliers && aStats.writableCount <= 1 && !hasAKeep;
        if (isARare) {
          rareNames.push(ac.key);
          if (!state.showRareColumns) continue;
        }
        attrCols.push({ meta: ac, stats: aStats, isRare: isARare });
      }
    }

    var prefCols = [];
    if (includePrefs && state.schema && Array.isArray(state.schema.preferenceColumns)) {
      for (var p = 0; p < state.schema.preferenceColumns.length; p++) {
        var pc = state.schema.preferenceColumns[p];
        var lblMap = ensurePrefOptionLabelMap(pc);
        var pStats = computeColumnStats(basisRows, "pref", pc.key, lblMap);
        var hasPKeep = hasBulkDraftForColumn("pref", pc.key) || hasColFilterForColumn("pref", pc.key);
        if (basisLen > 0 && pStats.supportedCount === 0 && !hasPKeep) continue;
        var isPRare = collapseOutliers && pStats.supportedCount <= 1 && !hasPKeep;
        if (isPRare) {
          rareNames.push(pc.label || pc.key);
          if (!state.showRareColumns) continue;
        }
        prefCols.push({ meta: pc, stats: pStats, isRare: isPRare });
      }
    }

    return { idCols: idCols, attrCols: attrCols, prefCols: prefCols, rareCount: rareNames.length, rareNames: rareNames };
  }

  function getPrefColDisplayLabel(prefColKey) {
    var pCols = (state.schema && Array.isArray(state.schema.preferenceColumns)) ? state.schema.preferenceColumns : [];
    for (var i = 0; i < pCols.length; i++) {
      if (pCols[i] && pCols[i].key === prefColKey) return pCols[i].label || pCols[i].key;
    }
    return prefColKey;
  }

  function setBulkDraftField(kind, key, rawVal) {
    if (kind === "room") {
      state.bulkDraft.room = isEmptyVal(rawVal) ? "" : String(rawVal).trim();
      return;
    }
    if (kind === "defaultState") {
      state.bulkDraft.defaultState = isEmptyVal(rawVal) ? "" : String(rawVal).trim();
      return;
    }
    var bucket = kind === "attr" ? state.bulkDraft.attributes : state.bulkDraft.preferences;
    if (isEmptyVal(rawVal)) {
      delete bucket[key];
    } else {
      bucket[key] = String(rawVal);
    }
  }

  function clearBulkDraft() {
    state.bulkDraft = { room: "", defaultState: "", attributes: {}, preferences: {} };
    renderMatrix();
  }

  function copyDeviceToBulkDraft(devId) {
    if (state.isUpdatingBulk) return;
    var dev = state.deviceById[devId];
    if (!dev) return;
    var fv = (state.filters && state.filters.fieldView) || "attrs";
    if (fv === "rooms") {
      var rmVal = dev.room || "Unassigned";
      setBulkDraftField("room", "room", rmVal);
      var dsVal = String(dev.defaultCurrentState || "").trim();
      if (dsVal) setBulkDraftField("defaultState", "defaultState", dsVal);
      showInlineNotice("Copied Room = " + rmVal + (dsVal ? (", Default State = " + dsVal) : "") + " from '" + dev.displayName + "'.", false);
      renderMatrix();
      return;
    }
    var includeAttrs = (fv === "attrs" || fv === "both");
    var includePrefs = (fv === "prefs" || fv === "both");
    var nextAttrs = includeAttrs ? {} : (state.bulkDraft.attributes || {});
    var nextPrefs = includePrefs ? {} : (state.bulkDraft.preferences || {});
    var copiedCount = 0;

    if (includeAttrs && dev.attributes) {
      for (var ak in dev.attributes) {
        if (!Object.prototype.hasOwnProperty.call(dev.attributes, ak)) continue;
        var arec = dev.attributes[ak];
        if (arec && arec.writable && !isEmptyVal(arec.value)) {
          nextAttrs[ak] = String(arec.value);
          copiedCount++;
        }
      }
    }
    if (includePrefs && dev.preferences) {
      for (var pk in dev.preferences) {
        if (!Object.prototype.hasOwnProperty.call(dev.preferences, pk)) continue;
        var prec = dev.preferences[pk];
        if (prec && !isEmptyVal(prec.value)) {
          nextPrefs[pk] = String(prec.value);
          copiedCount++;
        }
      }
    }

    state.bulkDraft = { room: state.bulkDraft.room || "", defaultState: state.bulkDraft.defaultState || "", attributes: nextAttrs, preferences: nextPrefs };
    if (copiedCount > 0) {
      showInlineNotice("Copied " + copiedCount + " value(s) from '" + dev.displayName + "'.", false);
    } else {
      showInlineNotice("'" + dev.displayName + "' has no populated editable values to copy.", true);
    }
    renderMatrix();
  }

  function copySingleCellToBulkDraft(devId, kind, key) {
    if (state.isUpdatingBulk) return;
    var dev = state.deviceById[devId];
    if (!dev) return;
    var val = null;
    var dispKey = key;
    if (kind === "room") {
      val = dev.room || "Unassigned";
      dispKey = "Room";
    } else if (kind === "defaultState") {
      var curDs = String(dev.defaultCurrentState || "").trim();
      val = curDs ? curDs : "__CLEAR__";
      dispKey = "Default State";
    } else if (kind === "attr" && dev.attributes && dev.attributes[key] && dev.attributes[key].writable) {
      val = dev.attributes[key].value;
    } else if (kind === "pref" && dev.preferences && dev.preferences[key]) {
      val = dev.preferences[key].value;
      dispKey = getPrefColDisplayLabel(key);
    }
    if (isEmptyVal(val)) return;
    setBulkDraftField(kind, key, String(val));
    showInlineNotice("Copied " + dispKey + " = " + (val === "__CLEAR__" ? "Unset" : val) + ".", false);
    renderMatrix();
  }
''' + "\n" + '''
  function syncBulkDraftIndicatorsOnly() {
    var visible = getVisibleDevices();
    var selectedVisible = getSelectedDevicesInList(visible);
    var draft = getNonEmptyBulkDraft();
    updateTopKpiCards(visible.length, selectedVisible.length, draft.count);
    var clrBtn = el("clearBulkDraftBtn");
    if (clrBtn) clrBtn.style.display = (draft.count > 0 && !state.isUpdatingBulk) ? "inline-block" : "none";
  }

  function populateFilterDropdowns() {
    if (window.initHubitatPrimeDropdowns && el("hbuSummaryControls")) {
      window.initHubitatPrimeDropdowns(el("hbuSummaryControls"));
    }
    renderAccordionsLists();
  }

  function renderHeaderMetaSelectHtml(filterKey, defaultLabel, items, currentVal, ariaLbl) {
    var filledCls = currentVal ? " is-filled" : "";
    var opts = '<option value="">' + esc(defaultLabel) + "</option>";
    for (var i = 0; i < items.length; i++) {
      var it = items[i];
      var v = (it && typeof it === "object") ? String(it.value) : String(it);
      var l = (it && typeof it === "object") ? String(it.label) : String(it);
      opts += '<option value="' + esc(v) + '"' + (v === currentVal ? " selected" : "") + ">" + esc(l) + "</option>";
    }
    return '<div class="hbu-hdr-flt-dd hbu-hdr-flt-dd-' + esc(filterKey) + '"><select class="rc-pv-select rc-pv-select-bulk' + filledCls + '" data-hdr-filter="' + esc(filterKey) + '" aria-label="' + esc(ariaLbl) + '">' + opts + "</select></div>";
  }

  function renderColHeaderFilterControlHtml(kind, colMeta) {
    var tok = kind + ":" + colMeta.key;
    var curVal = (state.filters.colFilters && state.filters.colFilters[tok]) ? String(state.filters.colFilters[tok]) : "";
    var filledCls = curVal ? " is-filled" : "";

    var isEnumAttr = (kind === "attr" && colMeta.control === "enum" && Array.isArray(colMeta.options) && colMeta.options.length > 0);
    var isBoolPref = (kind === "pref" && (colMeta.type === "bool" || colMeta.type === "boolean"));
    var isEnumPref = (kind === "pref" && Array.isArray(colMeta.options) && colMeta.options.length > 0);

    var fLabel = colMeta.label || colMeta.key;
    if (isEnumAttr || isBoolPref || isEnumPref) {
      var opts = '<option value="">All</option>';
      if (isEnumAttr) {
        for (var i = 0; i < colMeta.options.length; i++) {
          var ao = String(colMeta.options[i]);
          var av = "==" + ao;
          opts += '<option value="' + esc(av) + '"' + (curVal === av ? " selected" : "") + ">" + esc(ao) + "</option>";
        }
      } else if (isBoolPref) {
        opts += '<option value="==false"' + (curVal === "==false" ? " selected" : "") + '>false</option>';
        opts += '<option value="==true"' + (curVal === "==true" ? " selected" : "") + '>true</option>';
      } else if (isEnumPref) {
        for (var p = 0; p < colMeta.options.length; p++) {
          var po = colMeta.options[p];
          var pv = (po && typeof po === "object" && po.value !== undefined) ? String(po.value) : String(po);
          var pl = (po && typeof po === "object" && po.label !== undefined) ? String(po.label) : pv;
          var ev = "==" + pv;
          opts += '<option value="' + esc(ev) + '"' + (curVal === ev ? " selected" : "") + ">" + esc(pl) + "</option>";
        }
      }
      opts += '<option value="__sup__"' + (curVal === "__sup__" ? " selected" : "") + ">Has Value</option>";
      opts += '<option value="__na__"' + (curVal === "__na__" ? " selected" : "") + ">n/a only</option>";
      return '<select class="rc-pv-select rc-pv-select-bulk' + filledCls + '" data-col-flt-sel="' + esc(tok) + '" aria-label="Filter ' + esc(fLabel) + '">' + opts + "</select>";
    }

    return '<input type="text" class="hbu-bulk-in hbu-hdr-col-in' + filledCls + '" data-col-flt-in="' + esc(tok) + '" placeholder="All" value="' + esc(curVal) + '" title="Filter ' + esc(fLabel) + ': value, >50, >=80, <3000, !=0, * (has value), or n/a" aria-label="Filter ' + esc(fLabel) + '">';
  }
''' + "\n" + '''
  function renderReadOnlyDevicesList() {
    var roList = getReadOnlyDevices();
    var badge = el("readOnlyDevicesBadge");
    if (badge) badge.textContent = roList.length + " device" + (roList.length === 1 ? "" : "s");
    var box = el("readOnlyDevicesListBox");
    if (!box) return;
    if (roList.length === 0) {
      box.innerHTML = '<div class="p-3 text-center text-600 text-sm surface-ground border-1 surface-border border-round-lg">Every device on your hub exposes at least one editable attribute or driver preference in the matrix above.</div>';
      return;
    }
    var roCols = [
      { key: "device", label: "Device" },
      { key: "room", label: "Room" },
      { key: "defaultState", label: "Default State" },
      { key: "driver", label: "Driver" },
      { key: "protocol", label: "Protocol" }
    ];
    var html = '<div class="rc-readonly-list-wrap p-datatable p-component p-datatable-sm p-datatable-hoverable-rows"><table class="rc-readonly-table p-datatable-table"><thead class="p-datatable-thead"><tr>';
    for (var c = 0; c < roCols.length; c++) {
      var rc = roCols[c];
      var rSortCls = state.roSortCol === rc.key ? " is-sorted p-highlight" : "";
      html += '<th class="rc-sortable-th p-sortable-column' + rSortCls + '" data-ro-sort="' + rc.key + '"' + getAriaSortAttr(rc.key, state.roSortCol, state.roSortDir) + ' title="Click to sort by ' + rc.label + '"><span class="rc-th-inner"><span>' + rc.label + "</span>" + renderSortIconHtml(rc.key, state.roSortCol, state.roSortDir) + "</span></th>";
    }
    html += '</tr></thead><tbody class="p-datatable-tbody">';
    for (var i = 0; i < roList.length; i++) {
      var d = roList[i];
      var rName = d.room || "Unassigned";
      var unCls = (rName === "Unassigned") ? " is-unassigned" : "";
      var roomBadge = '<span class="rc-meta-pill rc-meta-room' + unCls + '"><i class="fa-regular fa-bed-front"></i><span>' + esc(rName) + "</span></span>";
      var dsName = String(d.defaultCurrentState || "").trim();
      var dsBadge = dsName
        ? ('<span class="rc-meta-pill"><span>' + esc(dsName) + "</span></span>")
        : '<span class="rc-meta-pill rc-meta-room is-unassigned"><span>Unset</span></span>';
      html += '<tr><td><span class="hbu-dev-title-wrap">' + renderPowerIconHtml(d) + '<span class="font-medium text-900">' + esc(d.displayName) + "</span></span></td>" +
        "<td>" + roomBadge + "</td>" +
        "<td>" + dsBadge + "</td>" +
        "<td>" + esc(d.driver || "") + "</td>" +
        '<td><span class="rc-meta-pill">' + esc(d.protocol || "") + "</span></td></tr>";
    }
    html += "</tbody></table></div>";
    box.innerHTML = html;
  }

  function renderAccordionsLists() {
    renderReadOnlyDevicesList();
    var uBox = el("undoHistoryListBox");
    if (uBox) {
      if (state.undoHistory.length === 0) {
        uBox.innerHTML = '<div class="surface-ground border-1 surface-border border-round-lg p-3 text-center text-600 text-sm">No Undo snapshots recorded yet. Every live bulk update records a pre-change snapshot automatically.</div>';
      } else {
        var uh = "";
        for (var u = 0; u < state.undoHistory.length; u++) {
          var un = state.undoHistory[u];
          var dt = un.createdAt ? new Date(un.createdAt).toLocaleString() : "";
          var detailParts = [];
          if (un.devicePreview) detailParts.push("Devices: " + esc(un.devicePreview));
          if (un.fieldPreview) detailParts.push("Fields: " + esc(un.fieldPreview));
          var detailLineHtml = detailParts.length > 0
            ? '<div class="text-sm text-500 line-height-3 mt-1">' + detailParts.join(" &middot; ") + "</div>"
            : "";
          uh += '<div class="surface-card border-1 surface-border border-round-lg p-3 flex flex-column lg:flex-row align-items-stretch lg:align-items-center justify-content-between gap-3">' +
            '<div class="flex align-items-center gap-3 flex-1 min-w-0">' +
              '<div class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem p-tag p-tag-info" aria-hidden="true"><i class="fa-regular fa-clock-rotate-left text-xl"></i></div>' +
              '<div class="flex-1 min-w-0">' +
                '<div class="font-semibold text-900 text-base">' + esc(un.summary) + "</div>" +
                '<div class="text-sm text-600 line-height-3 mt-1">' + esc(dt) + " &middot; " + (un.deviceCount || 0) + " device(s)</div>" +
                detailLineHtml +
              "</div>" +
            "</div>" +
            '<div class="flex flex-wrap align-items-center gap-2 flex-shrink-0">' +
              '<button type="button" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0" data-undo-id="' + esc(un.id) + '"><span class="p-button-icon p-button-icon-left fa-regular fa-rotate-left"></span><span class="p-button-label">Restore</span></button>' +
            "</div>" +
          "</div>";
        }
        uBox.innerHTML = uh;
      }
    }

    var uBadge = el("undoHistorySummaryBadge");
    if (uBadge) uBadge.textContent = state.undoHistory.length + " snapshot" + (state.undoHistory.length === 1 ? "" : "s");
    updateTopKpiCards();
  }

  function updateTopKpiCards() {
    var devCnt = state.devices.length;
    var attrDevCnt = 0;
    var prefDevCnt = 0;
    var editCnt = 0;
    for (var i = 0; i < devCnt; i++) {
      var d = state.devices[i];
      var ha = hasEditableAttributes(d);
      var hp = hasDriverPreferences(d);
      if (ha) attrDevCnt++;
      if (hp) prefDevCnt++;
      if (ha || hp) editCnt++;
    }
    var roCnt = devCnt - editCnt;
    var rmCnt = getSortedRoomNamesList().length;
    var drvCnt = (state.filtersMeta.drivers || []).length;

    if (el("kpiAuthorizedDevCnt")) el("kpiAuthorizedDevCnt").textContent = String(devCnt);
    if (el("kpiDeviceSubSummary")) {
      el("kpiDeviceSubSummary").textContent = attrDevCnt + " with attributes · " + prefDevCnt + " with preferences · " + rmCnt + " room" + (rmCnt === 1 ? "" : "s") + (roCnt > 0 ? (" · " + roCnt + " room/command-only") : "");
    }
    if (el("statusAuthorizedDevTxt")) el("statusAuthorizedDevTxt").textContent = devCnt + " hub device" + (devCnt === 1 ? "" : "s") + " available (" + editCnt + " with attributes/preferences" + (roCnt > 0 ? (", " + roCnt + " room/command-only") : "") + ")";

    var attrColsList = (state.schema && Array.isArray(state.schema.attributeColumns)) ? state.schema.attributeColumns : [];
    var attrFieldCnt = 0;
    for (var a = 0; a < attrColsList.length; a++) {
      if (attrColsList[a] && attrColsList[a].writable) attrFieldCnt++;
    }
    var prefFieldCnt = (state.schema && Array.isArray(state.schema.preferenceColumns)) ? state.schema.preferenceColumns.length : 0;
    var totalFields = attrFieldCnt + prefFieldCnt;

    if (el("kpiEditableFieldsCnt")) el("kpiEditableFieldsCnt").textContent = String(totalFields);
    if (el("kpiEditableFieldsSub")) {
      el("kpiEditableFieldsSub").textContent = attrFieldCnt + " attribute" + (attrFieldCnt === 1 ? "" : "s") + " · " + prefFieldCnt + " driver preference" + (prefFieldCnt === 1 ? "" : "s") + " · " + drvCnt + " driver" + (drvCnt === 1 ? "" : "s");
    }

    if (el("kpiUndoCnt")) el("kpiUndoCnt").textContent = String(state.undoHistory.length);
    if (el("kpiUndoSummary")) {
      if (state.undoHistory.length > 0) {
        var latest = state.undoHistory[0];
        var latestTxt = "just now";
        if (latest && latest.createdAt) {
          var dObj = new Date(latest.createdAt);
          var nowObj = new Date();
          var sameDay = dObj.getFullYear() === nowObj.getFullYear() && dObj.getMonth() === nowObj.getMonth() && dObj.getDate() === nowObj.getDate();
          var hm = String(dObj.getHours()).padStart(2, "0") + ":" + String(dObj.getMinutes()).padStart(2, "0");
          latestTxt = sameDay ? hm : (dObj.toLocaleDateString(undefined, { month: "short", day: "numeric" }) + " " + hm);
        }
        var lCnt = (latest && latest.deviceCount) ? latest.deviceCount : 0;
        el("kpiUndoSummary").textContent = "Latest: " + latestTxt + " (" + lCnt + " device" + (lCnt === 1 ? "" : "s") + ") · up to 15 saved";
      } else {
        el("kpiUndoSummary").textContent = "No updates recorded yet · up to 15 saved";
      }
    }
  }

  function checkNumericBoundsError(rawStr, minBound, maxBound, unitStr) {
    if (isEmptyVal(rawStr)) return "";
    var s = String(rawStr).trim();
    var num = Number(s);
    if (isNaN(num)) return "must be a number";
    var hasMin = (minBound !== null && minBound !== undefined && String(minBound) !== "" && !isNaN(Number(minBound)));
    var hasMax = (maxBound !== null && maxBound !== undefined && String(maxBound) !== "" && !isNaN(Number(maxBound)));
    var uPart = unitStr ? (" " + unitStr) : "";
    if (hasMin && hasMax && (num < Number(minBound) || num > Number(maxBound))) {
      return "valid range is " + minBound + " to " + maxBound + uPart;
    }
    if (hasMin && num < Number(minBound)) return "minimum is " + minBound + uPart;
    if (hasMax && num > Number(maxBound)) return "maximum is " + maxBound + uPart;
    return "";
  }

  function buildNumericInputRangeAttrs(colMeta, curVal, unitStr) {
    var hasMin = (colMeta.min !== null && colMeta.min !== undefined && String(colMeta.min) !== "" && !isNaN(Number(colMeta.min)));
    var hasMax = (colMeta.max !== null && colMeta.max !== undefined && String(colMeta.max) !== "" && !isNaN(Number(colMeta.max)));
    var ph = "&mdash;";
    var tip = "";
    var uPart = unitStr ? (" " + unitStr) : "";
    if (hasMin && hasMax) {
      ph = esc(colMeta.min + "\u2013" + colMeta.max);
      tip = "Valid range: " + colMeta.min + " to " + colMeta.max + uPart;
    } else if (hasMin) {
      ph = esc(">=" + colMeta.min);
      tip = "Minimum: " + colMeta.min + uPart;
    } else if (hasMax) {
      ph = esc("<=" + colMeta.max);
      tip = "Maximum: " + colMeta.max + uPart;
    }
    var err = checkNumericBoundsError(curVal, hasMin ? colMeta.min : null, hasMax ? colMeta.max : null, unitStr);
    if (err) tip = "Out of range (" + err + ")";
    return {
      placeholder: ph,
      invalidCls: err ? " is-invalid" : "",
      extraAttrs: (hasMin ? (' data-min="' + esc(colMeta.min) + '"') : "") +
        (hasMax ? (' data-max="' + esc(colMeta.max) + '"') : "") +
        (unitStr ? (' data-unit="' + esc(unitStr) + '"') : "") +
        (tip ? (' title="' + esc(tip) + '"') : "") +
        ' data-numeric="1"'
    };
  }

  function getSortedRoomNamesList() {
    var seen = {};
    var names = [];
    var metaRooms = (state.filtersMeta && Array.isArray(state.filtersMeta.rooms)) ? state.filtersMeta.rooms : [];
    for (var i = 0; i < metaRooms.length; i++) {
      var mr = String(metaRooms[i] || "").trim();
      if (mr && mr !== "Unassigned" && !seen[mr.toLowerCase()]) { seen[mr.toLowerCase()] = true; names.push(mr); }
    }
    var hRooms = Array.isArray(state.hubRooms) ? state.hubRooms : [];
    for (var j = 0; j < hRooms.length; j++) {
      var hr = String((hRooms[j] && hRooms[j].name) || "").trim();
      if (hr && hr !== "Unassigned" && !seen[hr.toLowerCase()]) { seen[hr.toLowerCase()] = true; names.push(hr); }
    }
    names.sort(byAlpha);
    return names;
  }

  function getRoomFilterOptions() {
    var names = getSortedRoomNamesList();
    var opts = [{ value: "Unassigned", label: "No Room" }];
    for (var i = 0; i < names.length; i++) {
      opts.push({ value: names[i], label: names[i] });
    }
    opts.sort(function(a, b) { return byAlpha(a.label, b.label); });
    return opts;
  }

  function getDeviceSupportedStateAttrs(d) {
    if (!d) return [];
    var seen = {};
    var out = [];
    function addAttr(rawA) {
      var a = String(rawA || "").trim();
      if (!a || /^[A-Za-z][A-Za-z0-9_]{0,63}$/.test(a) === false) return;
      if (/(token|password|secret|apikey|api_key|credential|authkey)/i.test(a)) return;
      var low = a.toLowerCase();
      if (low === "checkinterval" || low === "hubaccesstoken" || low === "mobiledeviceid") return;
      if (!seen[low]) { seen[low] = a; out.push(a); }
    }
    if (Array.isArray(d.stateAttrs)) { for (var i = 0; i < d.stateAttrs.length; i++) addAttr(d.stateAttrs[i]); }
    if (Array.isArray(d.extraStateAttrs)) { for (var j = 0; j < d.extraStateAttrs.length; j++) addAttr(d.extraStateAttrs[j]); }
    if (d.attributes && typeof d.attributes === "object") {
      for (var ak in d.attributes) { if (Object.prototype.hasOwnProperty.call(d.attributes, ak)) addAttr(ak); }
    }
    var hubAttrs = (state.hubDeviceAttrs && Array.isArray(state.hubDeviceAttrs[d.id])) ? state.hubDeviceAttrs[d.id] : [];
    for (var h = 0; h < hubAttrs.length; h++) addAttr(hubAttrs[h]);
    if (d.defaultCurrentState) addAttr(d.defaultCurrentState);
    out.sort(byAlpha);
    return out;
  }

  function getDefaultStateFilterOptions() {
    var seen = {};
    var names = [];
    for (var i = 0; i < state.devices.length; i++) {
      var ds = String(state.devices[i].defaultCurrentState || "").trim();
      if (ds && !seen[ds.toLowerCase()]) {
        seen[ds.toLowerCase()] = true;
        names.push(ds);
      }
    }
    names.sort(byAlpha);
    var opts = [
      { value: "__SET__", label: "Has Value" },
      { value: "__UNSET__", label: "No Default State" }
    ];
    for (var j = 0; j < names.length; j++) {
      opts.push({ value: names[j], label: names[j] });
    }
    opts.sort(function(a, b) { return byAlpha(a.label, b.label); });
    return opts;
  }

  function getBulkDefaultStateOptions(basisRows) {
    var rows = Array.isArray(basisRows) ? basisRows : [];
    var total = rows.length;
    var counts = {};
    var canonName = {};
    for (var i = 0; i < rows.length; i++) {
      var attrs = getDeviceSupportedStateAttrs(rows[i]);
      for (var j = 0; j < attrs.length; j++) {
        var an = attrs[j];
        var low = an.toLowerCase();
        if (!canonName[low]) canonName[low] = an;
        counts[low] = (counts[low] || 0) + 1;
      }
    }
    var curDraft = (state.bulkDraft && state.bulkDraft.defaultState) ? String(state.bulkDraft.defaultState).trim() : "";
    if (curDraft && curDraft !== "__CLEAR__" && !canonName[curDraft.toLowerCase()]) {
      canonName[curDraft.toLowerCase()] = curDraft;
      counts[curDraft.toLowerCase()] = 0;
    }
    var keys = Object.keys(canonName);
    keys.sort(function(a, b) { return byAlpha(canonName[a], canonName[b]); });
    var out = [];
    for (var k = 0; k < keys.length; k++) {
      var lk = keys[k];
      var nm = canonName[lk];
      var cnt = counts[lk] || 0;
      var lbl = (total > 1 && cnt > 0 && cnt < total) ? (nm + " (" + cnt + "/" + total + ")") : nm;
      out.push({ value: nm, label: lbl });
    }
    return out;
  }

  function renderBulkControlHtml(kind, colMeta, basisRows) {
    var key = colMeta.key;
    if (kind === "room") {
      var curRm = (state.bulkDraft && state.bulkDraft.room) ? String(state.bulkDraft.room).trim() : "";
      var rmFilledCls = curRm ? " is-filled" : "";
      var rmDis = state.isUpdatingBulk ? " disabled" : "";
      var rmOpts = '<option value="">&mdash;</option>';
      rmOpts += '<option value="Unassigned"' + (curRm === "Unassigned" ? " selected" : "") + '>Unassigned</option>';
      var rNames = getSortedRoomNamesList();
      for (var ri = 0; ri < rNames.length; ri++) {
        var rn = rNames[ri];
        rmOpts += '<option value="' + esc(rn) + '"' + (curRm === rn ? " selected" : "") + ">" + esc(rn) + "</option>";
      }
      return '<select class="hbu-bulk-sel rc-pv-select rc-pv-select-cell' + rmFilledCls + '" data-bulk-kind="room" data-bulk-key="room" aria-label="Bulk Room assignment"' + rmDis + ">" + rmOpts + "</select>";
    }
    if (kind === "defaultState") {
      var curDs = (state.bulkDraft && state.bulkDraft.defaultState) ? String(state.bulkDraft.defaultState).trim() : "";
      var dsFilledCls = curDs ? " is-filled" : "";
      var dsDis = state.isUpdatingBulk ? " disabled" : "";
      var dsOpts = '<option value="">&mdash;</option>';
      dsOpts += '<option value="__CLEAR__"' + (curDs === "__CLEAR__" ? " selected" : "") + '>Clear (Unset)</option>';
      var candList = getBulkDefaultStateOptions(basisRows);
      for (var di = 0; di < candList.length; di++) {
        var co = candList[di];
        dsOpts += '<option value="' + esc(co.value) + '"' + (curDs === co.value ? " selected" : "") + ">" + esc(co.label) + "</option>";
      }
      return '<select class="hbu-bulk-sel rc-pv-select rc-pv-select-cell' + dsFilledCls + '" data-bulk-kind="defaultState" data-bulk-key="defaultState" aria-label="Bulk Default Current State"' + dsDis + ">" + dsOpts + "</select>";
    }
    var bucket = (kind === "attr") ? state.bulkDraft.attributes : state.bulkDraft.preferences;
    var curVal = (bucket && Object.prototype.hasOwnProperty.call(bucket, key) && bucket[key] !== null && bucket[key] !== undefined) ? String(bucket[key]) : "";
    var filledCls = curVal.trim() !== "" ? " is-filled" : "";
    var disAttr = state.isUpdatingBulk ? " disabled" : "";

    if (kind === "attr") {
      if (!colMeta.writable) return "";
      if (colMeta.control === "enum" && Array.isArray(colMeta.options) && colMeta.options.length > 0) {
        var opts = '<option value="">&mdash;</option>';
        for (var i = 0; i < colMeta.options.length; i++) {
          var o = String(colMeta.options[i]);
          opts += '<option value="' + esc(o) + '"' + (curVal === o ? " selected" : "") + ">" + esc(o) + "</option>";
        }
        return '<select class="hbu-bulk-sel rc-pv-select rc-pv-select-cell' + filledCls + '" data-bulk-kind="attr" data-bulk-key="' + esc(key) + '" aria-label="Bulk value for ' + esc(key) + '"' + disAttr + ">" + opts + "</select>";
      }
      var isNumA = (colMeta.control === "number" || colMeta.control === "decimal");
      var inType = isNumA ? "number" : "text";
      var stepAttr = isNumA ? ' step="any"' : "";
      var aUnit = colMeta.unit || getDefaultAttrUnit(key);
      var rInfoA = isNumA ? buildNumericInputRangeAttrs(colMeta, curVal, aUnit) : { placeholder: "&mdash;", invalidCls: "", extraAttrs: "" };
      return '<input type="' + inType + '" class="hbu-bulk-in' + filledCls + rInfoA.invalidCls + '" placeholder="' + rInfoA.placeholder + '" value="' + esc(curVal) + '" data-bulk-kind="attr" data-bulk-key="' + esc(key) + '" aria-label="Bulk value for ' + esc(key) + '"' + stepAttr + rInfoA.extraAttrs + disAttr + ">";
    }
    if (kind === "pref") {
      if (colMeta.type === "bool" || colMeta.type === "boolean") {
        var low = curVal.toLowerCase();
        return '<select class="hbu-bulk-sel rc-pv-select rc-pv-select-cell' + filledCls + '" data-bulk-kind="pref" data-bulk-key="' + esc(key) + '" aria-label="Bulk preference ' + esc(key) + '"' + disAttr + '><option value="">&mdash;</option><option value="false"' + (low === "false" ? " selected" : "") + '>false</option><option value="true"' + (low === "true" ? " selected" : "") + ">true</option></select>";
      }
      if (Array.isArray(colMeta.options) && colMeta.options.length > 0) {
        var pOpts = '<option value="">&mdash;</option>';
        for (var pi = 0; pi < colMeta.options.length; pi++) {
          var po = colMeta.options[pi];
          var pv = (po && typeof po === "object" && po.value !== undefined) ? String(po.value) : String(po);
          var pl = (po && typeof po === "object" && po.label !== undefined) ? String(po.label) : pv;
          pOpts += '<option value="' + esc(pv) + '"' + (curVal === pv ? " selected" : "") + ">" + esc(pl) + "</option>";
        }
        return '<select class="hbu-bulk-sel rc-pv-select rc-pv-select-cell' + filledCls + '" data-bulk-kind="pref" data-bulk-key="' + esc(key) + '" aria-label="Bulk preference ' + esc(key) + '"' + disAttr + ">" + pOpts + "</select>";
      }
      var isNumP = (colMeta.type === "number" || colMeta.type === "decimal");
      var pInType = isNumP ? "number" : "text";
      var pStepAttr = isNumP ? ' step="any"' : "";
      var rInfoP = isNumP ? buildNumericInputRangeAttrs(colMeta, curVal, "") : { placeholder: "&mdash;", invalidCls: "", extraAttrs: "" };
      return '<input type="' + pInType + '" class="hbu-bulk-in' + filledCls + rInfoP.invalidCls + '" placeholder="' + rInfoP.placeholder + '" value="' + esc(curVal) + '" data-bulk-kind="pref" data-bulk-key="' + esc(key) + '" aria-label="Bulk preference ' + esc(key) + '"' + pStepAttr + rInfoP.extraAttrs + disAttr + ">";
    }
    return "";
  }

  function renderSortIconHtml(colToken, activeCol, activeDir) {
    var curCol = (activeCol !== undefined) ? activeCol : state.sortCol;
    var curDir = (activeDir !== undefined) ? activeDir : state.sortDir;
    if (curCol !== colToken) return '<i class="fa-regular fa-sort rc-sort-icon" aria-hidden="true"></i>';
    return curDir === -1
      ? '<i class="fa-regular fa-arrow-down rc-sort-icon" aria-hidden="true"></i>'
      : '<i class="fa-regular fa-arrow-up rc-sort-icon" aria-hidden="true"></i>';
  }

  function getAriaSortAttr(colToken, activeCol, activeDir) {
    var curCol = (activeCol !== undefined) ? activeCol : state.sortCol;
    var curDir = (activeDir !== undefined) ? activeDir : state.sortDir;
    if (curCol !== colToken) return ' aria-sort="none"';
    return curDir === -1 ? ' aria-sort="descending"' : ' aria-sort="ascending"';
  }

  function formatDisplayVal(val, unit, isBool, optLabelMap) {
    if (val === null || val === undefined || val === "") return '<span class="hbu-col-sub">&mdash;</span>';
    if (isBool || val === true || val === false) {
      var b = (val === true || String(val) === "true" || String(val) === "on");
      return '<span class="hbu-bool-pill ' + (b ? "hbu-bool-on" : "hbu-bool-off") + '">' + esc(String(val)) + "</span>";
    }
    if (String(val) === "on" || String(val) === "off") {
      var isOn = String(val) === "on";
      return '<span class="hbu-bool-pill ' + (isOn ? "hbu-bool-on" : "hbu-bool-off") + '">' + esc(String(val)) + "</span>";
    }
    var rawStr = String(val);
    if (optLabelMap && Object.prototype.hasOwnProperty.call(optLabelMap, rawStr)) {
      var lbl = optLabelMap[rawStr];
      var shortLbl = lbl.length > 28 ? (lbl.substring(0, 26) + "...") : lbl;
      return '<span title="' + esc(lbl + " (" + rawStr + ")") + '">' + esc(shortLbl) + "</span>";
    }
    var uStr = unit ? String(unit) : "";
    var alreadyHasUnit = uStr && rawStr.slice(-uStr.length).toLowerCase() === uStr.toLowerCase();
    return esc(rawStr) + ((uStr && !alreadyHasUnit) ? ' <span class="hbu-col-sub">' + esc(uStr) + "</span>" : "");
  }
''' + "\n" + '''
  function getEffectiveViewportHeight() {
    var vh = window.innerHeight || document.documentElement.clientHeight || 800;
    try {
      if (window.top && window.top !== window && window.top.innerHeight && window.top.innerHeight < vh) {
        vh = window.top.innerHeight;
      }
    } catch (e) {}
    return vh;
  }

  function findOuterScrollHost(startEl) {
    var cur = startEl ? startEl.parentElement : null;
    while (cur && cur !== document.body && cur !== document.documentElement) {
      var st = window.getComputedStyle(cur);
      var oy = st ? st.overflowY : "";
      if ((oy === "auto" || oy === "scroll") && cur.clientHeight > 200) {
        return cur;
      }
      cur = cur.parentElement;
    }
    return document.scrollingElement || document.documentElement;
  }

  function syncMatrixMaxHeight() {
    var cardEl = el("deviceMatrixCard");
    var wrapEl = el("matrixTableWrap");
    if (!cardEl || !wrapEl || !cardEl.open) return;

    var winH = getEffectiveViewportHeight();
    var outerHost = findOuterScrollHost(cardEl);
    var isDocHost = (outerHost === document.documentElement || outerHost === document.body);
    var availH = isDocHost ? winH : Math.min(winH, outerHost.clientHeight || winH);

    var prevWrapTop = wrapEl.scrollTop;
    wrapEl.style.maxHeight = "0px";
    wrapEl.style.minHeight = "0px";
    wrapEl.style.height = "0px";
    wrapEl.style.borderWidth = "0px";

    var probeNodes = [
      document.querySelector("footer"),
      document.querySelector(".mdl-mini-footer"),
      document.getElementById("Done"),
      document.getElementById("removeApp"),
      el("undoHistoryAccordion"),
      document.querySelector("form")
    ];
    var maxBot = 0;
    for (var i = 0; i < probeNodes.length; i++) {
      var pn = probeNodes[i];
      if (!pn) continue;
      var pr = pn.getBoundingClientRect();
      if (pr.height > 0 && pr.bottom > maxBot) maxBot = pr.bottom;
    }
    var hostTop = isDocHost ? 0 : outerHost.getBoundingClientRect().top;
    var hostScroll = isDocHost ? (window.pageYOffset || document.documentElement.scrollTop || 0) : outerHost.scrollTop;
    var nonMatrixH = maxBot > 0 ? ((maxBot - hostTop) + hostScroll) : Math.max(300, outerHost.scrollHeight);

    wrapEl.style.height = "";
    wrapEl.style.minHeight = "";
    wrapEl.style.borderWidth = "";

    var targetMaxH = Math.max(250, Math.floor(availH - nonMatrixH - 14));
    wrapEl.style.maxHeight = targetMaxH + "px";

    var docEl = document.scrollingElement || document.documentElement;
    var hostOverflow = outerHost.scrollHeight - (isDocHost ? winH : outerHost.clientHeight);
    var docOverflow = docEl.scrollHeight - winH;
    var extraOverflow = Math.max(hostOverflow, docOverflow);
    if (extraOverflow > 0) {
      var curRenderedH = wrapEl.offsetHeight;
      var trimmedH = Math.max(250, curRenderedH - extraOverflow - 4);
      wrapEl.style.maxHeight = trimmedH + "px";
    }
    wrapEl.scrollTop = prevWrapTop;
  }

  function renderMatrix() {
    var wrapEl = el("matrixTableWrap");
    var prevScrollTop = wrapEl ? wrapEl.scrollTop : 0;
    var prevScrollLeft = wrapEl ? wrapEl.scrollLeft : 0;

    var visible = getVisibleDevices();
    var selectedVisible = getSelectedDevicesInList(visible);
    var draft = getNonEmptyBulkDraft();

    updateTopKpiCards();

    var rstBtn = el("resetFiltersBtn");
    if (rstBtn) {
      rstBtn.classList.toggle("rc-filter-toggle-active", hasAnyActiveFilter());
    }

    var fv = (state.filters && state.filters.fieldView) || "attrs";
    if (el("legendAttrDotWrap")) el("legendAttrDotWrap").style.display = (fv === "attrs" || fv === "both") ? "inline-flex" : "none";
    if (el("legendPrefDotWrap")) el("legendPrefDotWrap").style.display = (fv === "prefs" || fv === "both") ? "inline-flex" : "none";
    if (el("readOnlyDevicesAccordion")) el("readOnlyDevicesAccordion").style.display = (fv === "rooms") ? "none" : "";

    var hiddenMatchCnt = countHiddenMatchingDevicesInAllDevicesView();
    var hiddenBtn = el("hiddenViewMatchesBtn");
    if (hiddenBtn) {
      if (visible.length > 0 && hasAnyMetaFilter() && hiddenMatchCnt > 0) {
        hiddenBtn.style.display = "inline-flex";
        hiddenBtn.textContent = "+" + hiddenMatchCnt + " matching device" + (hiddenMatchCnt === 1 ? "" : "s") + " in Rooms & Default State";
        hiddenBtn.title = "Switch to Rooms, Default State & Commands view to also show " + hiddenMatchCnt + " matching device" + (hiddenMatchCnt === 1 ? "" : "s") + " without editable attributes/preferences";
      } else {
        hiddenBtn.style.display = "none";
      }
    }

    var rareBtn = el("toggleRareColsBtn");
    var emptyEl = el("emptyMatrixState");
    var tableEl = el("matrixTable");
    if (state.devices.length === 0) {
      if (rareBtn) rareBtn.style.display = "none";
      tableEl.style.display = "none";
      emptyEl.style.display = "block";
      emptyEl.innerHTML = '<i class="fa-regular fa-spinner fa-spin mr-2"></i>Loading hub devices...';
      syncMatrixMaxHeight();
      return;
    }

    tableEl.style.display = "table";
    emptyEl.style.display = "none";

    var prevFocusSpec = null;
    var actEl = document.activeElement;
    if (actEl && el("matrixThead") && el("matrixThead").contains(actEl) && actEl.tagName === "INPUT") {
      prevFocusSpec = {
        id: actEl.id || "",
        colFlt: actEl.getAttribute("data-col-flt-in") || "",
        selStart: typeof actEl.selectionStart === "number" ? actEl.selectionStart : null,
        selEnd: typeof actEl.selectionEnd === "number" ? actEl.selectionEnd : null
      };
    }

    var colBasis = visible;
    if (visible.length === 0) {
      colBasis = [];
      for (var fb = 0; fb < state.devices.length; fb++) {
        if (matchesFieldView(state.devices[fb], fv)) colBasis.push(state.devices[fb]);
      }
    }
    var cols = getActiveColumns(colBasis);
    if (rareBtn) {
      if (cols.rareCount > 0) {
        rareBtn.style.display = "inline-flex";
        rareBtn.classList.toggle("is-active", Boolean(state.showRareColumns));
        var rPreview = cols.rareNames.slice(0, 3).join(", ") + (cols.rareNames.length > 3 ? ", ..." : "");
        rareBtn.textContent = state.showRareColumns
          ? ("Hide " + cols.rareCount + " rare column" + (cols.rareCount === 1 ? "" : "s"))
          : ("+" + cols.rareCount + " rare column" + (cols.rareCount === 1 ? "" : "s") + " (" + rPreview + ")");
        rareBtn.title = (state.showRareColumns ? "Hide" : "Show") + " single-device outlier column(s): " + cols.rareNames.join(", ");
      } else {
        rareBtn.style.display = "none";
      }
    }
    var allVisChecked = visible.length > 0 && selectedVisible.length === visible.length;
    var devSortCls = state.sortCol === "id:device" ? " is-sorted p-highlight" : "";

    var theadHtml = '<tr class="hbu-col-hdr-row">';
    theadHtml += '<th class="hbu-sticky-chk"><input type="checkbox" id="hdrSelectAllChk"' + (allVisChecked ? " checked" : "") + ' title="Select / Deselect all visible devices"></th>';
    theadHtml += '<th class="hbu-sticky-dev rc-sortable-th p-sortable-column' + devSortCls + '" data-sort-col="id:device"' + getAriaSortAttr("id:device") + ' title="Click to sort by Device"><div class="hbu-col-title rc-th-inner"><span>Device</span>' + renderSortIconHtml("id:device") + '</div><div class="hbu-col-sub">' + visible.length + " device" + (visible.length === 1 ? "" : "s") + " (" + selectedVisible.length + " selected)</div></th>";

    for (var ic = 0; ic < cols.idCols.length; ic++) {
      var iTok = "id:" + cols.idCols[ic].key;
      var iSortCls = state.sortCol === iTok ? " is-sorted p-highlight" : "";
      theadHtml += '<th class="rc-sortable-th p-sortable-column' + iSortCls + '" data-sort-col="' + esc(iTok) + '"' + getAriaSortAttr(iTok) + ' title="Click to sort by ' + esc(cols.idCols[ic].label) + '"><div class="hbu-col-title rc-th-inner"><span>' + esc(cols.idCols[ic].label) + "</span>" + renderSortIconHtml(iTok) + '</div><div class="hbu-col-sub">&nbsp;</div></th>';
    }
    for (var ac = 0; ac < cols.attrCols.length; ac++) {
      var aMeta = cols.attrCols[ac].meta;
      var aStats = cols.attrCols[ac].stats;
      var aTok = "attr:" + aMeta.key;
      var aSortCls = state.sortCol === aTok ? " is-sorted p-highlight" : "";
      var subCls = aStats.distinctCount > 1 ? "is-mixed" : (aStats.distinctCount === 1 ? "is-uniform" : "");
      var subTip = aStats.distinctCount === 1 ? "All selected devices currently share this value" : (aStats.distinctCount > 1 ? "Selected devices currently have different values" : "");
      var hint = aMeta.commandHint || "Writable";
      theadHtml += '<th class="hbu-th-attr rc-sortable-th p-sortable-column' + aSortCls + '" data-sort-col="' + esc(aTok) + '"' + getAriaSortAttr(aTok) + ' title="Editable Attribute: ' + esc(aMeta.key + " (" + hint + ") — Click to sort") + '"><div class="hbu-col-title rc-th-inner"><span>' + esc(aMeta.key) + "</span>" + renderSortIconHtml(aTok) +
        '</div><div class="hbu-col-sub ' + subCls + '"' + (subTip ? (' title="' + esc(subTip) + '"') : "") + ">" + esc(aStats.summary) + "</div></th>";
    }
    for (var pc = 0; pc < cols.prefCols.length; pc++) {
      var pMeta = cols.prefCols[pc].meta;
      var pStats = cols.prefCols[pc].stats;
      var pTok = "pref:" + pMeta.key;
      var pSortCls = state.sortCol === pTok ? " is-sorted p-highlight" : "";
      var pSubCls = pStats.distinctCount > 1 ? "is-mixed" : (pStats.distinctCount === 1 ? "is-uniform" : "");
      var pSubTip = pStats.distinctCount === 1 ? "All selected devices currently share this setting" : (pStats.distinctCount > 1 ? "Selected devices currently have different settings" : "");
      var pDispLbl = pMeta.label || pMeta.key;
      var pKeyBracket = (Array.isArray(pMeta.nativeKeys) && pMeta.nativeKeys.length > 0) ? pMeta.nativeKeys.join(", ") : pMeta.key;
      var pTitleDesc = (pMeta.title && pMeta.title !== pKeyBracket) ? (pMeta.title + " [" + pKeyBracket + "]") : pKeyBracket;
      theadHtml += '<th class="hbu-th-pref rc-sortable-th p-sortable-column' + pSortCls + '" data-sort-col="' + esc(pTok) + '"' + getAriaSortAttr(pTok) + ' title="Driver Preference: ' + esc(pTitleDesc + " (" + pMeta.type + ") — Click to sort") + '"><div class="hbu-col-title rc-th-inner"><span>' + esc(pDispLbl) + '</span><span class="rc-meta-pill">' + esc(pMeta.type) + "</span>" + renderSortIconHtml(pTok) + '</div><div class="hbu-col-sub ' + pSubCls + '"' + (pSubTip ? (' title="' + esc(pSubTip) + '"') : "") + ">" + esc(pStats.summary) + "</div></th>";
    }
    theadHtml += "</tr>";

    // Row 2: Inline Column Header Filters
    var curQ = state.filters.search || "";
    var fltRowHtml = '<tr class="hbu-col-flt-row">';
    fltRowHtml += '<th class="hbu-sticky-chk"><button type="button" id="hdrSelectedOnlyBtn" class="hbu-chk-flt-btn' + (state.filters.selectedOnly ? " is-active" : "") + '" aria-pressed="' + (state.filters.selectedOnly ? "true" : "false") + '" title="' + (state.filters.selectedOnly ? "Showing selected devices only — click to show all" : "Filter: Show selected devices only") + '"><i class="fa-regular fa-filter"></i></button></th>';
    fltRowHtml += '<th class="hbu-sticky-dev"><div class="hbu-hdr-flt-group">' +
      '<div class="hbu-hdr-search-wrap"><i class="fa-regular fa-magnifying-glass hbu-hdr-search-ico" aria-hidden="true"></i>' +
      '<input type="text" id="hdrSearchInput" class="hbu-bulk-in hbu-hdr-search-in' + (curQ ? " is-filled" : "") + '" placeholder="Search..." value="' + esc(curQ) + '" aria-label="Search device, room, driver">' +
      (curQ ? '<button type="button" id="hdrClearSearchBtn" class="hbu-hdr-clear-btn" title="Clear search" aria-label="Clear search"><i class="fa-regular fa-xmark"></i></button>' : "") +
      "</div>" +
      renderHeaderMetaSelectHtml("category", "All Categories", CATEGORY_FILTER_OPTIONS, state.filters.category, "Filter by Category") +
      renderHeaderMetaSelectHtml("protocol", "All Protocols", state.filtersMeta.protocols || [], state.filters.protocol, "Filter by Protocol") +
      "</div></th>";

    for (var fic = 0; fic < cols.idCols.length; fic++) {
      if (cols.idCols[fic].key === "room") {
        fltRowHtml += '<th><div class="hbu-hdr-flt-group">' +
          renderHeaderMetaSelectHtml("room", "All Rooms", getRoomFilterOptions(), state.filters.room, "Filter by Room") +
          "</div></th>";
      } else if (cols.idCols[fic].key === "defaultState") {
        fltRowHtml += '<th><div class="hbu-hdr-flt-group">' +
          renderHeaderMetaSelectHtml("defaultState", "All States", getDefaultStateFilterOptions(), state.filters.defaultState, "Filter by Default Current State") +
          "</div></th>";
      } else if (cols.idCols[fic].key === "driver") {
        fltRowHtml += '<th><div class="hbu-hdr-flt-group">' +
          renderHeaderMetaSelectHtml("driver", "All Drivers", state.filtersMeta.drivers || [], state.filters.driver, "Filter by Driver") +
          renderHeaderMetaSelectHtml("capability", "All Capabilities", state.filtersMeta.capabilities || [], state.filters.capability, "Filter by Capability") +
          "</div></th>";
      } else {
        fltRowHtml += "<th></th>";
      }
    }
    for (var fac = 0; fac < cols.attrCols.length; fac++) {
      fltRowHtml += '<th class="hbu-th-attr">' + renderColHeaderFilterControlHtml("attr", cols.attrCols[fac].meta) + "</th>";
    }
    for (var fpc = 0; fpc < cols.prefCols.length; fpc++) {
      fltRowHtml += '<th class="hbu-th-pref">' + renderColHeaderFilterControlHtml("pref", cols.prefCols[fpc].meta) + "</th>";
    }
    fltRowHtml += "</tr>";

    el("matrixThead").innerHTML = theadHtml + fltRowHtml;
    if (window.initHubitatPrimeDropdowns) window.initHubitatPrimeDropdowns(el("matrixThead"));
    var hdrRow1 = el("matrixThead").querySelector("tr.hbu-col-hdr-row");
    if (hdrRow1 && hdrRow1.offsetHeight) tableEl.style.setProperty("--hbu-hdr-r1-h", hdrRow1.offsetHeight + "px");
    if (prevFocusSpec) {
      var restoreEl = prevFocusSpec.id
        ? el(prevFocusSpec.id)
        : (prevFocusSpec.colFlt ? el("matrixThead").querySelector('input[data-col-flt-in="' + prevFocusSpec.colFlt + '"]') : null);
      if (restoreEl) {
        try {
          restoreEl.focus({ preventScroll: true });
          if (prevFocusSpec.selStart !== null && typeof restoreEl.setSelectionRange === "function") {
            restoreEl.setSelectionRange(prevFocusSpec.selStart, prevFocusSpec.selEnd);
          }
        } catch (eFocus) {}
      }
    }

    var tbodyHtml = "";
    if (visible.length === 0) {
      var totalColCount = 2 + cols.idCols.length + cols.attrCols.length + cols.prefCols.length;
      if (hiddenMatchCnt > 0) {
        var viewNameHint = (fv === "prefs") ? "driver preferences" : ((fv === "both") ? "editable attributes or driver preferences" : "editable attributes");
        tbodyHtml = '<tr><td colspan="' + totalColCount + '" class="p-4 text-center text-600 text-sm"><div class="flex flex-column align-items-center justify-content-center gap-2">' +
          "<div>No devices with " + viewNameHint + " match the active filters, while <strong>" + hiddenMatchCnt + " hub device" + (hiddenMatchCnt === 1 ? "" : "s") + "</strong> match across all devices.</div>" +
          '<button type="button" class="p-button p-component p-button-primary p-button-rounded rc-sensor-mini-btn white-space-nowrap" data-switch-field-view="rooms"><span class="p-button-icon p-button-icon-left fa-regular fa-bed-front"></span><span class="p-button-label">Show ' + hiddenMatchCnt + ' in Rooms, Default State &amp; Commands</span></button>' +
          "</div></td></tr>";
      } else {
        tbodyHtml = '<tr><td colspan="' + totalColCount + '" class="p-4 text-center text-600 text-sm">No devices match the active header filters. Adjust any column filter above or click <strong>Reset</strong> in the Device Matrix header.</td></tr>';
      }
    }
    for (var r = 0; r < visible.length; r++) {
      var d = visible[r];
      var isSel = Boolean(state.selectedIds[d.id]);
      var trCls = isSel ? "is-selected" : "";
      var rName = d.room || "Unassigned";
      var unCls = (rName === "Unassigned") ? " is-unassigned" : "";
      var roomBadge = '<span class="rc-meta-pill rc-meta-room' + unCls + '"><i class="fa-regular fa-bed-front"></i><span>' + esc(rName) + "</span></span>";

      tbodyHtml += '<tr class="' + trCls + '" data-dev-id="' + esc(d.id) + '">';
      tbodyHtml += '<td class="hbu-sticky-chk"><input type="checkbox" class="hbu-row-chk" data-dev-id="' + esc(d.id) + '"' + (isSel ? " checked" : "") + "></td>";
      tbodyHtml += '<td class="hbu-sticky-dev is-copyable" data-copy-dev="' + esc(d.id) + '" title="Click to copy all values from ' + esc(d.displayName) + ' to Review & Bulk Update"><span class="hbu-dev-title-wrap">' + renderPowerIconHtml(d) + '<span class="hbu-dev-name">' + esc(d.displayName) + "</span></span></td>";

      for (var ric = 0; ric < cols.idCols.length; ric++) {
        var idKey = cols.idCols[ric].key;
        if (idKey === "room") {
          var isRmVer = Boolean(state.verifiedCells[d.id + ":room:room"]);
          var rmTdCls = "is-copyable" + (isRmVer ? " is-verified" : "");
          tbodyHtml += '<td class="' + rmTdCls + '" data-copy-cell-dev="' + esc(d.id) + '" data-copy-cell-kind="room" data-copy-cell-key="room" title="Click to copy Room = ' + esc(rName) + ' to Bulk Update"><div class="hbu-cell-wrap">' + roomBadge + (isRmVer ? '<i class="fa-regular fa-check text-xs" aria-hidden="true"></i>' : "") + "</div></td>";
        } else if (idKey === "defaultState") {
          var dsCur = String(d.defaultCurrentState || "").trim();
          var isDsVer = Boolean(state.verifiedCells[d.id + ":defaultState:defaultState"]);
          var dsTdCls = "is-copyable" + (isDsVer ? " is-verified" : "");
          var dsBadgeHtml = dsCur
            ? ('<span class="rc-meta-pill"><span>' + esc(dsCur) + "</span></span>")
            : '<span class="rc-meta-pill rc-meta-room is-unassigned"><span>Unset</span></span>';
          tbodyHtml += '<td class="' + dsTdCls + '" data-copy-cell-dev="' + esc(d.id) + '" data-copy-cell-kind="defaultState" data-copy-cell-key="defaultState" title="Click to copy Default State = ' + esc(dsCur || "Unset") + ' to Bulk Update"><div class="hbu-cell-wrap">' + dsBadgeHtml + (isDsVer ? '<i class="fa-regular fa-check text-xs" aria-hidden="true"></i>' : "") + "</div></td>";
        } else if (idKey === "driver") {
          tbodyHtml += '<td class="is-copyable" data-copy-dev="' + esc(d.id) + '" title="Click to copy all values from ' + esc(d.displayName) + " (" + esc(d.driver || "") + ') to Review & Bulk Update">' + esc(d.driver || "") + "</td>";
        } else {
          tbodyHtml += "<td>" + esc(d[idKey] || "") + "</td>";
        }
      }

      for (var rac = 0; rac < cols.attrCols.length; rac++) {
        var aColMeta = cols.attrCols[rac].meta;
        var aKey = aColMeta.key;
        var aRec = d.attributes ? d.attributes[aKey] : null;
        if (!aRec || !aRec.writable) { tbodyHtml += '<td class="hbu-td-attr is-unsupported">n/a</td>'; continue; }
        var aUnit = aRec.unit || aColMeta.unit || cols.attrCols[rac].stats.unit || getDefaultAttrUnit(aKey);
        var isVer = Boolean(state.verifiedCells[d.id + ":attr:" + aKey]);
        var hasAVal = !isEmptyVal(aRec.value);
        var aTdCls = ["hbu-td-attr"];
        if (hasAVal) aTdCls.push("is-copyable");
        if (isVer) aTdCls.push("is-verified");
        var aCopyAttrs = hasAVal
          ? ' data-copy-cell-dev="' + esc(d.id) + '" data-copy-cell-kind="attr" data-copy-cell-key="' + esc(aKey) + '" title="Click to copy ' + esc(aKey + " = " + aRec.value + (aUnit ? (" " + aUnit) : "")) + ' to Review & Bulk Update"'
          : "";
        var aInner = '<div class="hbu-cell-wrap"><span>' + formatDisplayVal(aRec.value, aUnit, false) + "</span>" + (isVer ? '<i class="fa-regular fa-check text-xs" aria-hidden="true"></i>' : "") + "</div>";
        tbodyHtml += '<td class="' + aTdCls.join(" ") + '"' + aCopyAttrs + ">" + aInner + "</td>";
      }

      for (var rpc = 0; rpc < cols.prefCols.length; rpc++) {
        var pColMeta = cols.prefCols[rpc].meta;
        var pKey = pColMeta.key;
        var pOptMap = ensurePrefOptionLabelMap(pColMeta);
        var pRec = d.preferences ? d.preferences[pKey] : null;
        if (!pRec) { tbodyHtml += '<td class="hbu-td-pref is-unsupported">n/a</td>'; continue; }
        var isPrefVer = Boolean(state.verifiedCells[d.id + ":pref:" + pKey]);
        var hasPVal = !isEmptyVal(pRec.value);
        var pTdCls = ["hbu-td-pref"];
        if (hasPVal) pTdCls.push("is-copyable");
        if (isPrefVer) pTdCls.push("is-verified");
        var dispValHint = (hasPVal && pOptMap && Object.prototype.hasOwnProperty.call(pOptMap, String(pRec.value)))
          ? (pOptMap[String(pRec.value)] + " (" + pRec.value + ")")
          : String(pRec ? pRec.value : "");
        var pDispName = pColMeta.label || pKey;
        var pCopyAttrs = hasPVal
          ? ' data-copy-cell-dev="' + esc(d.id) + '" data-copy-cell-kind="pref" data-copy-cell-key="' + esc(pKey) + '" title="Click to copy ' + esc(pDispName + " = " + dispValHint) + ' to Bulk Update"'
          : "";
        var pInner = '<div class="hbu-cell-wrap"><span>' + formatDisplayVal(pRec.value, "", pRec.type === "bool", pOptMap) + "</span>" + (isPrefVer ? '<i class="fa-regular fa-check text-xs" aria-hidden="true"></i>' : "") + "</div>";
        tbodyHtml += '<td class="' + pTdCls.join(" ") + '"' + pCopyAttrs + ">" + pInner + "</td>";
      }
      tbodyHtml += "</tr>";
    }
    el("matrixTbody").innerHTML = tbodyHtml;

    var btnDis = state.isUpdatingBulk ? " disabled" : "";
    var btnIcon = state.isUpdatingBulk ? "fa-spinner fa-spin" : "fa-bolt";
    var btnLbl = state.bulkBtnStatusText || "Review & Bulk Update";
    var btnTip = state.isUpdatingBulk ? (state.bulkBtnStatusText || "Bulk update in progress...") : "Review planned per-device changes and update checked devices";
    var clrStyle = (draft.count > 0 && !state.isUpdatingBulk) ? "" : ' style="display:none;"';

    var tfootHtml = '<tr class="hbu-bulk-footer-row">';
    tfootHtml += '<td class="hbu-sticky-chk"></td>';
    tfootHtml += '<td class="hbu-sticky-dev"><div class="flex align-items-center justify-content-between gap-2">' +
      '<span id="bulkUpdateBtnWrap" class="hbu-btn-tip-wrap' + (state.isUpdatingBulk ? " is-disabled-wrap" : "") + '" title="' + esc(btnTip) + '">' +
      '<button type="button" id="bulkUpdateBtn" class="p-button p-component p-button-primary p-button-rounded rc-sensor-mini-btn"' + btnDis + ' title="' + esc(btnTip) + '">' +
      '<span id="bulkUpdateBtnIcon" class="p-button-icon p-button-icon-left fa-regular ' + btnIcon + '"></span>' +
      '<span id="bulkUpdateBtnLabel" class="p-button-label">' + esc(btnLbl) + "</span></button></span>" +
      '<button type="button" id="clearBulkDraftBtn" class="rc-inline-link-btn text-sm"' + clrStyle + ' title="Clear all values in bottom update row">Clear</button>' +
      "</div></td>";
    var bulkBasisRows = selectedVisible.length > 0 ? selectedVisible : visible;
    for (var fIdIdx = 0; fIdIdx < cols.idCols.length; fIdIdx++) {
      var fIdKey = cols.idCols[fIdIdx].key;
      if (fIdKey === "room") {
        tfootHtml += '<td class="hbu-foot-room">' + renderBulkControlHtml("room", { key: "room" }, bulkBasisRows) + "</td>";
      } else if (fIdKey === "defaultState") {
        tfootHtml += '<td class="hbu-foot-room">' + renderBulkControlHtml("defaultState", { key: "defaultState" }, bulkBasisRows) + "</td>";
      } else if (fIdKey === "driver") {
        var remSpan = Math.max(1, cols.idCols.length - fIdIdx);
        tfootHtml += '<td colspan="' + remSpan + '" class="text-sm text-600" id="bulkDraftSummaryCell" style="white-space:normal;min-width:170px;line-height:1.25;">Only Room, Default State, attributes &amp; preferences with a value will be updated</td>';
        break;
      } else {
        tfootHtml += "<td></td>";
      }
    }
    for (var bac = 0; bac < cols.attrCols.length; bac++) {
      tfootHtml += '<td class="hbu-foot-attr">' + renderBulkControlHtml("attr", cols.attrCols[bac].meta) + "</td>";
    }
    for (var bpc = 0; bpc < cols.prefCols.length; bpc++) {
      tfootHtml += '<td class="hbu-foot-pref">' + renderBulkControlHtml("pref", cols.prefCols[bpc].meta) + "</td>";
    }
    tfootHtml += "</tr>";
    el("matrixTfoot").innerHTML = tfootHtml;
    renderDraftSummaryCellContent();
    if (window.initHubitatPrimeDropdowns) window.initHubitatPrimeDropdowns(el("matrixTfoot"));
    var chkHdr = tableEl.querySelector("th.hbu-sticky-chk");
    if (chkHdr && chkHdr.offsetWidth) tableEl.style.setProperty("--hbu-chk-w", chkHdr.offsetWidth + "px");
    syncMatrixMaxHeight();

    if (wrapEl) {
      wrapEl.scrollTop = prevScrollTop;
      wrapEl.scrollLeft = prevScrollLeft;
    }
  }

'''
}