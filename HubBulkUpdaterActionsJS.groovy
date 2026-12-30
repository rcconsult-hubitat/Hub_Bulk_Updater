library(
    name: "HubBulkUpdaterActionsJS",
    namespace: "rcHubBulkUpdater",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Modals, Non-Blocking Client-Paced Bulk Update / Poll / Command / Undo Runners, Compact Bootstrap Hydration, and Event Bindings JS for Hub Bulk Updater."
)

// ============================================================================
// MODALS, CLIENT-PACED EXECUTION RUNNERS & SPA-SAFE EVENT BINDINGS
// ============================================================================

String getMatrixActionsControllerJs() {
    return '''
  function setBulkUpdateBtnDomState(busy, labelText, iconName) {
    state.isUpdatingBulk = Boolean(busy);
    state.bulkBtnStatusText = labelText || "";
    var btn = el("bulkUpdateBtn");
    var btnWrap = el("bulkUpdateBtnWrap");
    var lbl = el("bulkUpdateBtnLabel");
    var icn = el("bulkUpdateBtnIcon");
    var bTip = busy ? (labelText || "Bulk update in progress...") : "Review planned per-device changes and update checked devices";
    if (btn) { btn.disabled = Boolean(busy); btn.title = bTip; }
    if (btnWrap) { btnWrap.classList.toggle("is-disabled-wrap", Boolean(busy)); btnWrap.title = bTip; }
    if (lbl) lbl.textContent = labelText || "Review & Bulk Update";
    if (icn) icn.className = "p-button-icon p-button-icon-left fa-regular " + (iconName || (busy ? "fa-spinner fa-spin" : "fa-bolt"));
    var clr = el("clearBulkDraftBtn");
    if (clr && busy) clr.style.display = "none";
    var tfoot = el("matrixTfoot");
    if (tfoot) {
      var inputs = tfoot.querySelectorAll(".hbu-bulk-in, .hbu-bulk-sel");
      for (var i = 0; i < inputs.length; i++) {
        inputs[i].disabled = Boolean(busy);
        if (inputs[i]._pvSync) inputs[i]._pvSync();
      }
    }
  }

  function openModal(title, bodyHtml, footHtml, isReviewModal) {
    var dlg = el("rcMatrixDialog");
    if (!dlg) return;
    if (dlg.parentElement !== document.body) document.body.appendChild(dlg);
    var box = dlg.querySelector(".rc-matrix-dialog-box");
    if (box) box.classList.toggle("is-review-modal", Boolean(isReviewModal));
    var xBtn = el("rcMatrixDialogCloseBtn");
    if (xBtn) xBtn.style.display = state.modalBusyLock ? "none" : "";
    el("rcMatrixDialogTitle").textContent = title;
    el("rcMatrixDialogBody").innerHTML = bodyHtml;
    el("rcMatrixDialogFoot").innerHTML = footHtml || '<button type="button" class="p-button p-component p-button-rounded px-3" id="modalDefaultClose"><span class="p-button-label">Close</span></button>';
    dlg.style.display = "flex";
    dlg.classList.add("rc-modal-open");
    var defClose = el("modalDefaultClose");
    if (defClose) defClose.addEventListener("click", function(ev) { ev.preventDefault(); ev.stopPropagation(); closeModal(); });
  }

  function closeModal(force) {
    if (state.modalBusyLock && !force) return;
    var dlg = el("rcMatrixDialog");
    if (!dlg) return;
    dlg.classList.remove("rc-modal-open");
    dlg.style.display = "none";
  }
''' + "\n" + '''
  function formatPrefValShort(rawVal, pOptMap) {
    if (isEmptyVal(rawVal)) return "";
    var s = String(rawVal);
    if (pOptMap && Object.prototype.hasOwnProperty.call(pOptMap, s)) {
      return String(pOptMap[s] || s);
    }
    return s;
  }

  function valuesMatchSmart(curVal, targetVal) {
    if (isEmptyVal(curVal) || isEmptyVal(targetVal)) return false;
    var sA = String(curVal).trim();
    var sB = String(targetVal).trim();
    if (sA.toLowerCase() === sB.toLowerCase()) return true;
    var nA = Number(sA);
    var nB = Number(sB);
    if (!isNaN(nA) && !isNaN(nB) && sA !== "" && sB !== "") {
      return Math.abs(nA - nB) < 0.00001;
    }
    return false;
  }

  function validateBulkDraftRanges(draft, attrMetaByKey, prefMetaByKey) {
    for (var ak in draft.attributes) {
      var aMeta = attrMetaByKey[ak];
      if (!aMeta || (aMeta.control !== "number" && aMeta.control !== "decimal")) continue;
      var aUnit = aMeta.unit || getDefaultAttrUnit(ak);
      var aErr = checkNumericBoundsError(draft.attributes[ak], aMeta.min, aMeta.max, aUnit);
      if (aErr) {
        var badAEl = document.querySelector('#matrixTfoot input[data-bulk-kind="attr"][data-bulk-key="' + ak + '"]');
        if (badAEl && badAEl.focus) badAEl.focus();
        showInlineNotice("Invalid value for '" + ak + "' (" + draft.attributes[ak] + "): " + aErr + ".", true);
        return false;
      }
    }
    for (var pk in draft.preferences) {
      var pMeta = prefMetaByKey[pk];
      if (!pMeta || (pMeta.type !== "number" && pMeta.type !== "decimal")) continue;
      var pErr = checkNumericBoundsError(draft.preferences[pk], pMeta.min, pMeta.max, "");
      if (pErr) {
        var badPEl = document.querySelector('#matrixTfoot input[data-bulk-kind="pref"][data-bulk-key="' + pk + '"]');
        if (badPEl && badPEl.focus) badPEl.focus();
        var pLblErr = pMeta.label || pk;
        showInlineNotice("Invalid value for '" + pLblErr + "' (" + draft.preferences[pk] + "): " + pErr + ".", true);
        return false;
      }
    }
    return true;
  }

  function loadHubDevicesMetadataCatalog() {
    return fetch("/hub2/devicesList", { method: "GET", credentials: "same-origin", cache: "no-store" })
      .then(function(r) {
        if (!r || !r.ok || (r.redirected && r.url && r.url.indexOf("/login") !== -1)) return null;
        return r.json();
      })
      .then(function(payload) {
        var rows = (payload && Array.isArray(payload.devices)) ? payload.devices : [];
        if (rows.length === 0) return false;
        var defStates = {};
        var devAttrs = {};
        for (var i = 0; i < rows.length; i++) {
          var dObj = rows[i] && rows[i].data ? rows[i].data : null;
          if (!dObj || dObj.id === undefined || dObj.id === null) continue;
          var idStr = String(dObj.id).trim();
          if (!idStr) continue;
          var ds = String(dObj.defaultCurrentState || "").trim();
          defStates[idStr] = ds;
          var cStates = Array.isArray(dObj.currentStates) ? dObj.currentStates : [];
          var aList = [];
          for (var c = 0; c < cStates.length; c++) {
            var ck = cStates[c] && cStates[c].key ? String(cStates[c].key).trim() : "";
            if (ck && aList.indexOf(ck) < 0) aList.push(ck);
          }
          if (aList.length > 0) devAttrs[idStr] = aList;
          if (state.deviceById && state.deviceById[idStr]) {
            state.deviceById[idStr].defaultCurrentState = ds;
          }
        }
        state.hubDefaultStates = defStates;
        state.hubDeviceAttrs = devAttrs;
        return true;
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Failed loading /hub2/devicesList:", err && err.message ? err.message : err);
        return false;
      });
  }

  function loadHubRoomsCatalog() {
    return fetch("/room/listRoomsJson", { method: "GET", credentials: "same-origin" })
      .then(function(r) {
        if (!r || !r.ok || (r.redirected && r.url && r.url.indexOf("/login") !== -1)) return null;
        return r.json();
      })
      .then(function(arr) {
        if (!Array.isArray(arr)) return false;
        var parsed = [];
        for (var i = 0; i < arr.length; i++) {
          var it = arr[i];
          if (!it || it.id === undefined || it.id === null) continue;
          var cleanNm = String(it.name || "").trim();
          if (!cleanNm) continue;
          parsed.push({ id: Number(it.id), name: cleanNm, rawName: String(it.name || "") });
        }
        parsed.sort(function(a, b) { return byAlpha(a.name, b.name); });
        state.hubRooms = parsed;
        if (state.filtersMeta) {
          var merged = {};
          var outRooms = [];
          var existing = Array.isArray(state.filtersMeta.rooms) ? state.filtersMeta.rooms : [];
          for (var e = 0; e < existing.length; e++) {
            var er = String(existing[e] || "").trim();
            if (er && !merged[er.toLowerCase()]) { merged[er.toLowerCase()] = true; outRooms.push(er); }
          }
          for (var p = 0; p < parsed.length; p++) {
            if (!merged[parsed[p].name.toLowerCase()]) { merged[parsed[p].name.toLowerCase()] = true; outRooms.push(parsed[p].name); }
          }
          outRooms.sort(byAlpha);
          state.filtersMeta.rooms = outRooms;
        }
        return true;
      })
      .catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Could not load /room/listRoomsJson:", err && err.message ? err.message : err);
        return false;
      });
  }

  function resolveHubRoomIdByName(roomName) {
    var clean = String(roomName || "").trim();
    if (!clean || clean.toLowerCase() === "unassigned") return 0;
    var list = Array.isArray(state.hubRooms) ? state.hubRooms : [];
    for (var i = 0; i < list.length; i++) {
      if (list[i].name.toLowerCase() === clean.toLowerCase()) return Number(list[i].id) || 0;
    }
    return null;
  }

  function fetchDeviceFullJson(devId) {
    return fetch("/device/fullJson/" + encodeURIComponent(String(devId)), { method: "GET", credentials: "same-origin", cache: "no-store" })
      .then(function(r) {
        if (!r || !r.ok || (r.redirected && r.url && r.url.indexOf("/login") !== -1)) {
          throw new Error("Could not read /device/fullJson/" + devId + " (HTTP " + (r ? r.status : "error") + ")");
        }
        return r.json();
      });
  }

  function postDevicePreferencesAndTriggerUpdated(fj, stagedPrefMap, explicitDefState) {
    var dev = (fj && fj.device) ? fj.device : null;
    if (!dev || !dev.id) return Promise.resolve(true);
    var settingsArr = Array.isArray(fj.settings) ? fj.settings : [];
    var prefsOut = [];
    var seen = {};
    for (var s = 0; s < settingsArr.length; s++) {
      var st = settingsArr[s];
      if (!st || !st.name) continue;
      var nm = String(st.name);
      seen[nm] = true;
      var tp = String(st.type || "text");
      var hasStaged = Object.prototype.hasOwnProperty.call(stagedPrefMap, nm);
      var val = hasStaged ? stagedPrefMap[nm] : st.value;
      if (tp === "bool" || tp === "boolean") {
        val = (val === true || String(val).toLowerCase() === "true");
      } else if (tp === "number" && (val === null || val === "null")) {
        val = "";
      }
      prefsOut.push({ name: nm, type: tp, value: val });
    }
    for (var pk in stagedPrefMap) {
      if (!Object.prototype.hasOwnProperty.call(stagedPrefMap, pk) || seen[pk]) continue;
      var sVal = stagedPrefMap[pk];
      var infType = (typeof sVal === "boolean") ? "bool" : ((!isNaN(Number(sVal)) && String(sVal).trim() !== "") ? "number" : "text");
      prefsOut.push({ name: pk, type: infType, value: sVal });
    }
    var rawDefState = (explicitDefState !== undefined && explicitDefState !== null)
      ? String(explicitDefState).trim()
      : String(dev.defaultCurrentState || "").trim();
    var preservedDefState = (rawDefState === "None" || rawDefState === "__CLEAR__") ? "" : rawDefState;
    var payload = {
      deviceId: dev.id,
      id: dev.id,
      version: dev.version,
      defaultCurrentState: preservedDefState,
      commandRetry: Boolean(dev.retryEnabled),
      showOnHome: dev.showOnHome !== false,
      preferences: prefsOut
    };
    return fetch("/device/preference/save", {
      method: "POST",
      credentials: "same-origin",
      cache: "no-store",
      headers: { "Content-Type": "application/json; charset=UTF-8" },
      body: JSON.stringify(payload)
    }).then(function(r) {
      if (!r || !r.ok || (r.redirected && r.url && r.url.indexOf("/login") !== -1)) {
        throw new Error("Driver updated() preference save failed (HTTP " + (r ? r.status : "error") + ")");
      }
      return true;
    });
  }

  function syncDeviceHardwareAndRoom(devId, changeSpec) {
    if (!changeSpec) return Promise.resolve(true);
    var reqRoom = changeSpec.room ? String(changeSpec.room).trim() : "";
    var reqDefState = changeSpec.defaultCurrentState ? String(changeSpec.defaultCurrentState).trim() : "";
    var reqPrefs = (changeSpec.preferences && typeof changeSpec.preferences === "object") ? changeSpec.preferences : {};
    var prefKeys = Object.keys(reqPrefs);
    if (!reqRoom && !reqDefState && prefKeys.length === 0) return Promise.resolve(true);

    var ensureRooms = (reqRoom && (!Array.isArray(state.hubRooms) || state.hubRooms.length === 0))
      ? loadHubRoomsCatalog()
      : Promise.resolve(true);

    return ensureRooms.then(function() {
      return fetchDeviceFullJson(devId);
    }).then(function(fj) {
      var chain = Promise.resolve(fj);
      if (reqRoom) {
        chain = chain.then(function(curFj) {
          var dv = curFj.device || {};
          var targetRoomId = resolveHubRoomIdByName(reqRoom);
          if (targetRoomId === null) throw new Error("Room '" + reqRoom + "' not found on hub.");
          var keepDefState = String(dv.defaultCurrentState || "").trim();
          var dashIds = Array.isArray(curFj.dashboards)
            ? curFj.dashboards.filter(function(d) { return d && d.selected; }).map(function(d) { return d.id; })
            : [];
          var model = {
            name: dv.name,
            label: dv.label,
            zigbeeId: dv.zigbeeId,
            maxEvents: dv.maxEvents,
            maxStates: dv.maxStates,
            spammyThreshold: dv.spammyThreshold,
            deviceNetworkId: dv.deviceNetworkId,
            deviceTypeId: dv.deviceTypeId,
            deviceTypeReadableType: dv.deviceTypeReadableType,
            roomId: targetRoomId,
            defaultCurrentState: keepDefState,
            showOnHome: dv.showOnHome !== false,
            meshEnabled: dv.meshEnabled,
            retryEnabled: dv.retryEnabled,
            meshFullSync: dv.meshFullSync,
            homeKitEnabled: curFj.homeKitEnabled,
            locationId: dv.locationId,
            hubId: dv.hubId,
            groupId: dv.groupId,
            dashboardIds: dashIds,
            tags: dv.tags,
            defaultIcon: dv.defaultIcon || dv.icon,
            notes: dv.notes || "",
            id: dv.id,
            version: dv.version,
            controllerType: dv.controllerType
          };
          var params = new URLSearchParams();
          Object.keys(model).forEach(function(k) {
            var v = model[k];
            if (v === true) params.append(k, "on");
            else if (Array.isArray(v)) {
              for (var ai = 0; ai < v.length; ai++) params.append(k, v[ai] !== null && v[ai] !== undefined ? String(v[ai]) : "");
            } else if (v !== false) {
              params.append(k, (v !== null && v !== undefined) ? String(v) : "");
            }
          });
          return fetch("/device/update", {
            method: "POST",
            credentials: "same-origin",
            cache: "no-store",
            headers: { "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8" },
            body: params.toString()
          }).then(function(ur) {
            if (!ur || !ur.ok || (ur.redirected && ur.url && ur.url.indexOf("/login") !== -1)) {
              throw new Error("Device Room update failed (HTTP " + (ur ? ur.status : "error") + ")");
            }
            return ur.json();
          }).then(function(uj) {
            if (!uj || uj.status !== "success") {
              throw new Error("Hub rejected Room update for device #" + devId);
            }
            return fetchDeviceFullJson(devId);
          }).then(function(verFj) {
            var savedRoomId = Number((verFj && verFj.device && verFj.device.roomId) || 0);
            if (savedRoomId !== Number(targetRoomId)) {
              throw new Error("Hub did not persist Room '" + reqRoom + "' on device #" + devId);
            }
            return verFj;
          });
        });
      }
      if (reqDefState) {
        chain = chain.then(function(curFj) {
          var targetDefState = (reqDefState === "__CLEAR__" || reqDefState === "None") ? "" : reqDefState;
          var setUrl = "/device/setDefaultCurrentState?id=" + encodeURIComponent(String(devId)) + "&currentState=" + encodeURIComponent(targetDefState);
          return fetch(setUrl, {
            method: "GET",
            credentials: "same-origin",
            cache: "no-store"
          }).then(function(dsResp) {
            if (!dsResp || !dsResp.ok || (dsResp.redirected && dsResp.url && dsResp.url.indexOf("/login") !== -1)) {
              throw new Error("Default Current State update failed (HTTP " + (dsResp ? dsResp.status : "error") + ")");
            }
            return fetchDeviceFullJson(devId);
          }).then(function(verFj) {
            var savedDs = String((verFj && verFj.device && verFj.device.defaultCurrentState) || "").trim();
            if (savedDs === "None") savedDs = "";
            if (savedDs === targetDefState) return verFj;
            var isLinkedDev = Boolean(verFj && verFj.device && String(verFj.device.linkedDevice) === "true");
            if (isLinkedDev) {
              throw new Error("Hub did not persist Default Current State '" + (targetDefState || "Unset") + "' on linked device #" + devId);
            }
            return postDevicePreferencesAndTriggerUpdated(verFj, {}, targetDefState).then(function() {
              return fetchDeviceFullJson(devId);
            }).then(function(retryFj) {
              var retryDs = String((retryFj && retryFj.device && retryFj.device.defaultCurrentState) || "").trim();
              if (retryDs === "None") retryDs = "";
              if (retryDs !== targetDefState) {
                throw new Error("Hub did not persist Default Current State '" + (targetDefState || "Unset") + "' on device #" + devId);
              }
              return retryFj;
            });
          }).then(function(okFj) {
            var finalDs = String((okFj && okFj.device && okFj.device.defaultCurrentState) || "").trim();
            if (finalDs === "None") finalDs = "";
            if (state.hubDefaultStates) state.hubDefaultStates[String(devId)] = finalDs;
            if (state.deviceById && state.deviceById[String(devId)]) {
              state.deviceById[String(devId)].defaultCurrentState = finalDs;
            }
            return okFj;
          });
        });
      }
      if (prefKeys.length > 0) {
        chain = chain.then(function(curFj) {
          var gatePrefs = {};
          var hasGate = false;
          var otherCount = 0;
          for (var i = 0; i < prefKeys.length; i++) {
            var pk = prefKeys[i];
            if (/advanced|options|enable/i.test(pk) && typeof reqPrefs[pk] === "boolean") {
              gatePrefs[pk] = reqPrefs[pk];
              hasGate = true;
            } else {
              otherCount++;
            }
          }
          if (hasGate && otherCount > 0) {
            return postDevicePreferencesAndTriggerUpdated(curFj, gatePrefs)
              .then(function() { return fetchDeviceFullJson(devId); })
              .then(function(freshFj) { return postDevicePreferencesAndTriggerUpdated(freshFj, reqPrefs); });
          }
          return postDevicePreferencesAndTriggerUpdated(curFj, reqPrefs);
        });
      }
      return chain;
    });
  }

''' + "\n" + '''
  function openReviewBulkUpdateModal() {
    if (state.isUpdatingBulk || state.modalBusyLock) return;
    var draft = getNonEmptyBulkDraft();
    if (draft.count === 0) {
      showInlineNotice("Select a Room, Default State, or enter at least one attribute or preference value in the bottom row first.", true);
      return;
    }
    var visible = getVisibleDevices();
    var targets = getSelectedDevicesInList(visible).slice().sort(function(a, b) {
      return byAlpha(a.displayName, b.displayName);
    });
    if (targets.length === 0) {
      showInlineNotice("Select one or more devices to update.", true);
      return;
    }

    var attrMetaByKey = {};
    var aCols = (state.schema && state.schema.attributeColumns) || [];
    for (var ai = 0; ai < aCols.length; ai++) attrMetaByKey[aCols[ai].key] = aCols[ai];
    var prefMetaByKey = {};
    var pCols = (state.schema && state.schema.preferenceColumns) || [];
    for (var pi = 0; pi < pCols.length; pi++) prefMetaByKey[pCols[pi].key] = pCols[pi];

    if (!validateBulkDraftRanges(draft, attrMetaByKey, prefMetaByKey)) return;

    var sortedAttrKeys = Object.keys(draft.attributes).sort(byAlpha);
    var sortedPrefKeys = Object.keys(draft.preferences).sort(function(a, b) {
      var la = (prefMetaByKey[a] && prefMetaByKey[a].label) ? prefMetaByKey[a].label : a;
      var lb = (prefMetaByKey[b] && prefMetaByKey[b].label) ? prefMetaByKey[b].label : b;
      return byAlpha(la, lb);
    });
    var sortedPrefSummaryNames = sortedPrefKeys.map(function(pk) {
      return (prefMetaByKey[pk] && prefMetaByKey[pk].label) ? prefMetaByKey[pk].label : pk;
    });
    var changedKeysList = (draft.room ? ["Room"] : [])
      .concat(draft.defaultState ? ["Default State"] : [])
      .concat(sortedAttrKeys)
      .concat(sortedPrefSummaryNames);

    function resolveSupportedDeviceStateAttr(d, reqAttr) {
      var supported = getDeviceSupportedStateAttrs(d);
      var low = String(reqAttr || "").toLowerCase();
      for (var s = 0; s < supported.length; s++) {
        if (supported[s].toLowerCase() === low) return supported[s];
      }
      return "";
    }

    function computePlan(forceMatching) {
      var planRows = [];
      var expectedTargets = {};
      var unsupportedCount = 0;
      var alreadyMatchedDevCount = 0;
      var skippedFieldCount = 0;

      for (var i = 0; i < targets.length; i++) {
        var d = targets[i];
        var devRoom = "";
        var devDefState = "";
        var prevDefState = "";
        var devAttrs = {};
        var devPrefs = {};
        var expectedPrefCols = {};
        var chips = [];
        var supportedAny = false;
        var matchedOnDev = 0;

        if (draft.room) {
          supportedAny = true;
          var curRoom = d.room || "Unassigned";
          if (!forceMatching && valuesMatchSmart(curRoom, draft.room)) {
            matchedOnDev++;
            skippedFieldCount++;
          } else {
            devRoom = draft.room;
            chips.push('<span class="hbu-review-change-chip is-attr"><strong>Room</strong>: ' + esc(curRoom) + " &rarr; <strong>" + esc(draft.room) + "</strong></span>");
          }
        }

        if (draft.defaultState) {
          var curDs = String(d.defaultCurrentState || "").trim();
          if (draft.defaultState === "__CLEAR__") {
            supportedAny = true;
            if (!forceMatching && !curDs) {
              matchedOnDev++;
              skippedFieldCount++;
            } else {
              devDefState = "__CLEAR__";
              prevDefState = curDs;
              chips.push('<span class="hbu-review-change-chip is-attr"><strong>Default State</strong>: ' + esc(curDs || "Unset") + " &rarr; <strong>Unset</strong></span>");
            }
          } else {
            var matchedAttr = resolveSupportedDeviceStateAttr(d, draft.defaultState);
            if (matchedAttr) {
              supportedAny = true;
              if (!forceMatching && curDs === matchedAttr) {
                matchedOnDev++;
                skippedFieldCount++;
              } else {
                devDefState = matchedAttr;
                prevDefState = curDs;
                chips.push('<span class="hbu-review-change-chip is-attr"><strong>Default State</strong>: ' + esc(curDs || "Unset") + " &rarr; <strong>" + esc(matchedAttr) + "</strong></span>");
              }
            }
          }
        }

        for (var ka = 0; ka < sortedAttrKeys.length; ka++) {
          var ak = sortedAttrKeys[ka];
          if (d.attributes && d.attributes[ak] && d.attributes[ak].writable) {
            supportedAny = true;
            var curA = d.attributes[ak].value;
            var reqA = draft.attributes[ak];
            if (!forceMatching && valuesMatchSmart(curA, reqA)) {
              matchedOnDev++;
              skippedFieldCount++;
              continue;
            }
            devAttrs[ak] = reqA;
            var unitA = d.attributes[ak].unit || (attrMetaByKey[ak] && attrMetaByKey[ak].unit) || getDefaultAttrUnit(ak);
            var oldADisp = !isEmptyVal(curA) ? (String(curA) + (unitA ? (" " + unitA) : "")) : "";
            var newADisp = String(reqA) + (unitA ? (" " + unitA) : "");
            chips.push('<span class="hbu-review-change-chip is-attr"><strong>' + esc(ak) + "</strong>: " + (oldADisp ? (esc(oldADisp) + " &rarr; ") : "") + "<strong>" + esc(newADisp) + "</strong></span>");
          }
        }
        for (var kp = 0; kp < sortedPrefKeys.length; kp++) {
          var pk = sortedPrefKeys[kp];
          if (d.preferences && d.preferences[pk]) {
            supportedAny = true;
            var pRec = d.preferences[pk];
            var pType = pRec.type;
            var nativePk = pRec.nativeKey ? String(pRec.nativeKey) : pk;
            var pColLbl = (prefMetaByKey[pk] && prefMetaByKey[pk].label) ? prefMetaByKey[pk].label : pk;
            var typedVal = (pType === "bool" || pType === "boolean")
              ? (String(draft.preferences[pk]).toLowerCase() === "true")
              : draft.preferences[pk];
            var curP = pRec.value;
            if (!forceMatching && valuesMatchSmart(curP, typedVal)) {
              matchedOnDev++;
              skippedFieldCount++;
              continue;
            }
            devPrefs[nativePk] = typedVal;
            expectedPrefCols[pk] = typedVal;
            var pOptMap = prefMetaByKey[pk] ? ensurePrefOptionLabelMap(prefMetaByKey[pk]) : null;
            var oldPDisp = formatPrefValShort(curP, pOptMap);
            var newPDisp = formatPrefValShort(typedVal, pOptMap);
            var chipPrefName = (nativePk !== pColLbl) ? (pColLbl + " [" + nativePk + "]") : pColLbl;
            chips.push('<span class="hbu-review-change-chip is-pref"><strong>' + esc(chipPrefName) + "</strong>: " + (oldPDisp ? (esc(oldPDisp) + " &rarr; ") : "") + "<strong>" + esc(newPDisp) + "</strong></span>");
          }
        }
        if (chips.length > 0) {
          var cSpec = { deviceId: d.id, attributes: devAttrs, preferences: devPrefs };
          if (devRoom) cSpec.room = devRoom;
          if (devDefState) {
            cSpec.defaultCurrentState = devDefState;
            cSpec.prevDefaultCurrentState = prevDefState;
          }
          planRows.push({
            device: d,
            changeSpec: cSpec,
            chipsHtml: chips.join(""),
            opCount: chips.length
          });
          expectedTargets[d.id] = { room: devRoom, defaultState: devDefState, attributes: devAttrs, preferences: expectedPrefCols };
        } else if (supportedAny && matchedOnDev > 0) {
          alreadyMatchedDevCount++;
        } else {
          unsupportedCount++;
        }
      }

      return {
        planRows: planRows,
        expectedTargets: expectedTargets,
        unsupportedCount: unsupportedCount,
        alreadyMatchedDevCount: alreadyMatchedDevCount,
        skippedFieldCount: skippedFieldCount
      };
    }

    var initialCheck = computePlan(false);
    if (initialCheck.planRows.length === 0 && initialCheck.alreadyMatchedDevCount === 0) {
      showInlineNotice("None of the selected devices support the entered attribute or preference value(s).", true);
      return;
    }
    var hasAnyPreMatched = (initialCheck.alreadyMatchedDevCount > 0 || initialCheck.skippedFieldCount > 0);
    var forceMatchingState = false;
    var activePlan = initialCheck;

    function renderReviewModalView() {
      activePlan = computePlan(forceMatchingState);
      var planRows = activePlan.planRows;
      var notes = [];
      if (activePlan.alreadyMatchedDevCount > 0) {
        notes.push('<span class="hbu-text-success">' + activePlan.alreadyMatchedDevCount + " already match (skipped)</span>");
      }
      if (activePlan.unsupportedCount > 0) {
        notes.push('<span class="text-500">' + activePlan.unsupportedCount + " unsupported</span>");
      }
      var notesHtml = notes.length > 0 ? (" &middot; " + notes.join(" &middot; ")) : "";
      var summaryLead = planRows.length > 0
        ? ("<strong>" + planRows.length + " device" + (planRows.length === 1 ? "" : "s") + "</strong> will be updated" + notesHtml + ". Only attributes &amp; preferences with a value are applied.")
        : ('<span class="hbu-text-success">All ' + activePlan.alreadyMatchedDevCount + " matching device" + (activePlan.alreadyMatchedDevCount === 1 ? "" : "s") + " already have the requested value(s)</span> &mdash; 0 radio commands needed.");

      var forceToggleHtml = hasAnyPreMatched
        ? ('<div id="hbuForceMatchWrap" class="flex align-items-center mt-2 py-1">' +
            '<div class="p-inputswitch p-component p-inputswitch-fixed-width mr-3' + (forceMatchingState ? " p-highlight" : "") + '" data-pc-name="inputswitch" data-pc-section="root" style="position:relative;">' +
              '<input type="checkbox" role="switch" id="hbuForceMatchingChk" class="p-inputswitch-input" aria-checked="' + (forceMatchingState ? "true" : "false") + '"' + (forceMatchingState ? " checked" : "") + '>' +
              '<span class="p-inputswitch-slider" data-pc-section="slider"></span>' +
            '</div>' +
            '<label for="hbuForceMatchingChk" class="ml-1 cursor-pointer pl-2 rc-pv-switch-label">Also re-send values to devices that already match</label>' +
          '</div>')
        : "";

      var tablePartHtml = "";
      if (planRows.length > 0) {
        tablePartHtml = '<div class="hbu-review-table-wrap p-datatable p-component p-datatable-sm"><table class="hbu-review-table p-datatable-table"><thead class="p-datatable-thead"><tr><th>Device</th><th>Updates to Apply</th><th style="text-align:right;">Status</th></tr></thead><tbody class="p-datatable-tbody">';
        for (var r = 0; r < planRows.length; r++) {
          var pr = planRows[r];
          var rd = pr.device;
          var rName = rd.room || "Unassigned";
          var unCls = (rName === "Unassigned") ? " is-unassigned" : "";
          var roomBadge = '<span class="rc-meta-pill rc-meta-room' + unCls + '"><i class="fa-regular fa-bed-front"></i><span>' + esc(rName) + "</span></span>";
          tablePartHtml += '<tr id="hbuRevRow_' + r + '"><td><div class="hbu-dev-row-inner"><span class="hbu-dev-title-wrap">' + renderPowerIconHtml(rd) + '<span class="font-medium text-900">' + esc(rd.displayName) + "</span></span>" + roomBadge + "</div></td>" +
            '<td style="white-space:normal;">' + pr.chipsHtml + "</td>" +
            '<td style="text-align:right;white-space:nowrap;"><span id="hbuRevStat_' + r + '" class="rc-meta-pill">Pending</span></td></tr>';
        }
        tablePartHtml += "</tbody></table></div>";
      }

      var bodyHtml = '<div class="surface-ground border-1 surface-border border-round-lg p-3' + (planRows.length > 0 ? " mb-3" : "") + '">' +
        '<div id="hbuReviewProgressText" class="text-sm text-700 line-height-3">' + summaryLead + "</div>" +
        forceToggleHtml +
        '<div id="hbuReviewProgressWrap" class="mt-2" style="display:none;"><div class="hbu-review-progress-track"><div id="hbuReviewProgressBar" class="hbu-review-progress-bar"></div></div></div>' +
        "</div>" + tablePartHtml;

      var revDis = (planRows.length === 0);
      var revTip = revDis
        ? "All matching devices already have the requested value(s) — enable the toggle above to force re-send"
        : ("Apply planned updates to " + planRows.length + " device" + (planRows.length === 1 ? "" : "s"));
      var footHtml = '<button type="button" class="p-button p-component p-button-text p-button-rounded px-3" id="hbuRevCancelBtn"><span class="p-button-label">Cancel</span></button>' +
        '<span id="hbuRevApproveBtnWrap" class="hbu-btn-tip-wrap' + (revDis ? " is-disabled-wrap" : "") + '" title="' + esc(revTip) + '">' +
        '<button type="button" class="p-button p-component p-button-primary p-button-rounded px-3" id="hbuRevApproveBtn"' + (revDis ? " disabled" : "") + ' title="' + esc(revTip) + '"><span id="hbuRevApproveIcon" class="p-button-icon p-button-icon-left fa-regular fa-check"></span><span id="hbuRevApproveLbl" class="p-button-label">Approve &amp; Update (' + planRows.length + ")</span></button></span>";

      openModal("Review & Bulk Update", bodyHtml, footHtml, true);
      if (window.initHubitatPrimeSwitches) window.initHubitatPrimeSwitches(el("rcMatrixDialogBody"));

      var fChk = el("hbuForceMatchingChk");
      if (fChk) {
        fChk.addEventListener("change", function(ev) {
          ev.stopPropagation();
          if (state.isUpdatingBulk || state.modalBusyLock) return;
          forceMatchingState = Boolean(this.checked);
          renderReviewModalView();
        });
      }

      var cancelBtn = el("hbuRevCancelBtn");
      if (cancelBtn) cancelBtn.addEventListener("click", function(ev) { ev.preventDefault(); ev.stopPropagation(); closeModal(); });

      var approveBtn = el("hbuRevApproveBtn");
      if (approveBtn) {
        approveBtn.addEventListener("click", function(ev) {
          ev.preventDefault();
          ev.stopPropagation();
          if (state.isUpdatingBulk || state.modalBusyLock || activePlan.planRows.length === 0) return;

          var runRows = activePlan.planRows;
          var runExpected = activePlan.expectedTargets;
          state.modalBusyLock = true;
          var xBtn = el("rcMatrixDialogCloseBtn");
          if (xBtn) xBtn.style.display = "none";
          if (cancelBtn) cancelBtn.style.display = "none";
          var fWrap = el("hbuForceMatchWrap");
          if (fWrap) fWrap.style.display = "none";
          approveBtn.disabled = true;
          approveBtn.title = "Bulk update in progress...";
          var approveWrap = el("hbuRevApproveBtnWrap");
          if (approveWrap) { approveWrap.classList.add("is-disabled-wrap"); approveWrap.title = "Bulk update in progress..."; }
          var pWrap = el("hbuReviewProgressWrap");
          if (pWrap) pWrap.style.display = "block";

          var batchId = "b_" + Date.now() + "_" + Math.floor(Math.random() * 10000);
          var succeededCount = 0;
          var failedCount = 0;
          var totalOps = 0;
          var stepFailures = [];
''' + "\n" + '''
          function runNextDevice(idx) {
            if (el("deviceMatrixCard") === null || !document.body.contains(el("deviceMatrixCard"))) return;
            var item = runRows[idx];
            var rowEl = el("hbuRevRow_" + idx);
            var statEl = el("hbuRevStat_" + idx);
            var pTxt = el("hbuReviewProgressText");
            var pBar = el("hbuReviewProgressBar");
            var appIcon = el("hbuRevApproveIcon");
            var appLbl = el("hbuRevApproveLbl");

            var stepLabel = "Updating " + (idx + 1) + " / " + runRows.length + "...";
            if (appIcon) appIcon.className = "p-button-icon p-button-icon-left fa-regular fa-spinner fa-spin";
            if (appLbl) appLbl.textContent = stepLabel;
            setBulkUpdateBtnDomState(true, stepLabel, "fa-spinner fa-spin");
            if (pTxt) pTxt.innerHTML = "Updating device <strong>" + (idx + 1) + " of " + runRows.length + "</strong>: " + esc(item.device.displayName) + "...";
            if (rowEl) {
              rowEl.classList.add("is-active-row");
              if (rowEl.scrollIntoView) rowEl.scrollIntoView({ block: "nearest" });
            }
            if (statEl) {
              statEl.className = "rc-meta-pill rc-status-running";
              statEl.innerHTML = '<i class="fa-regular fa-spinner fa-spin"></i><span>Updating...</span>';
            }

            apiPost("/api/bulk/apply", {
              dryRun: false,
              undoBatchId: batchId,
              silentBatchStep: true,
              changes: [item.changeSpec]
            }).then(function(res) {
              if (rowEl) rowEl.classList.remove("is-active-row");
              if (res && Array.isArray(res.undoHistory)) state.undoHistory = res.undoHistory;
              var r0 = (res && Array.isArray(res.results) && res.results[0]) ? res.results[0] : null;
              var hasErr = !res || res.ok === false || (r0 && (r0.ok === false || (Array.isArray(r0.errors) && r0.errors.length > 0)));
              if (hasErr) {
                failedCount++;
                var errMsg = (r0 && Array.isArray(r0.errors) && r0.errors.join("; ")) || (r0 && r0.error) || (res && res.error) || "Update failed";
                stepFailures.push({
                  deviceId: String(item.device.id || item.changeSpec.deviceId || ""),
                  displayName: String(item.device.displayName || ""),
                  error: errMsg
                });
                if (statEl) {
                  statEl.className = "rc-meta-pill rc-status-err";
                  statEl.title = errMsg;
                  statEl.innerHTML = '<i class="fa-regular fa-triangle-exclamation"></i><span>Failed</span>';
                }
                return null;
              }
              return syncDeviceHardwareAndRoom(item.changeSpec.deviceId, item.changeSpec).then(function() {
                succeededCount++;
                totalOps += (res.totalOperations || item.opCount);
                if (statEl) {
                  statEl.className = "rc-meta-pill rc-status-done";
                  statEl.innerHTML = '<i class="fa-regular fa-check"></i><span>Updated</span>';
                }
              });
            }).catch(function(err) {
              var errDetail = err && err.message ? err.message : "Request error";
              if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Bulk update step failed:", errDetail);
              if (rowEl) rowEl.classList.remove("is-active-row");
              failedCount++;
              stepFailures.push({
                deviceId: String(item.device.id || item.changeSpec.deviceId || ""),
                displayName: String(item.device.displayName || ""),
                error: errDetail
              });
              if (statEl) {
                statEl.className = "rc-meta-pill rc-status-err";
                statEl.title = errDetail;
                statEl.innerHTML = '<i class="fa-regular fa-triangle-exclamation"></i><span>Failed</span>';
              }
            }).then(function() {
              if (pBar) pBar.style.width = Math.round(((idx + 1) / runRows.length) * 100) + "%";
              if (idx + 1 < runRows.length) {
                var stepDelay = Math.max(0, Math.min(Number(state.defaultPacingMs !== undefined ? state.defaultPacingMs : 75), 500));
                setTimeout(function() { runNextDevice(idx + 1); }, stepDelay);
              } else {
                var finalSummaryStr = (failedCount > 0)
                  ? ("Updated " + succeededCount + " of " + runRows.length + " device(s) (" + changedKeysList.join(", ") + "; " + failedCount + " failed)")
                  : ("Updated " + succeededCount + " device(s) (" + changedKeysList.join(", ") + ")");
                apiPost("/api/bulk/apply", {
                  finalizeBatch: true,
                  undoBatchId: batchId,
                  summary: finalSummaryStr,
                  stepFailures: stepFailures
                }).then(function(finRes) {
                  if (finRes && Array.isArray(finRes.undoHistory)) state.undoHistory = finRes.undoHistory;
                }).catch(function(finErr) {
                  if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Batch summary finalize failed:", finErr && finErr.message ? finErr.message : finErr);
                }).then(function() {
                  renderAccordionsLists();
                });
                if (pTxt) pTxt.innerHTML = "Verifying updated states across <strong>" + succeededCount + "</strong> device(s)...";
                setTimeout(function() {
                  if (el("deviceMatrixCard") === null || !document.body.contains(el("deviceMatrixCard"))) return;
                  reloadBootstrapData(true, runExpected).then(function() {
                    if (failedCount === 0) state.bulkDraft = { room: "", defaultState: "", attributes: {}, preferences: {} };
                    setBulkUpdateBtnDomState(false, "", "fa-bolt");
                    renderMatrix();
                    state.modalBusyLock = false;
                    if (xBtn) xBtn.style.display = "";
                    if (pTxt) {
                      pTxt.innerHTML = (failedCount === 0)
                        ? ('<span class="hbu-text-success">Completed:</span> Updated <strong>' + succeededCount + " of " + runRows.length + "</strong> device" + (runRows.length === 1 ? "" : "s") + " (" + totalOps + " operation" + (totalOps === 1 ? "" : "s") + "). Pre-change snapshot saved to Undo History.")
                        : ('Completed with errors: <strong>' + succeededCount + " updated</strong>, <strong>" + failedCount + " failed</strong> (hover Failed status for details).");
                    }
                    var footEl = el("rcMatrixDialogFoot");
                    if (footEl) {
                      footEl.innerHTML = '<button type="button" class="p-button p-component p-button-primary p-button-rounded px-3" id="hbuRevDoneBtn"><span class="p-button-icon p-button-icon-left fa-regular fa-check"></span><span class="p-button-label">Done</span></button>';
                      var doneBtn = el("hbuRevDoneBtn");
                      if (doneBtn) doneBtn.addEventListener("click", function(e2) { e2.preventDefault(); e2.stopPropagation(); closeModal(true); });
                    }
                  });
                }, 700);
              }
            });
          }

          runNextDevice(0);
        });
      }
    }

    renderReviewModalView();
  }

  var verifiedCellsTimer = null;

  function reloadBootstrapData(skipCache, verifyAgainstTargets, rethrowOnErr) {
    return Promise.all([
      apiGet("/api/bootstrap" + (skipCache ? "?skipCache=true" : "")),
      loadHubDevicesMetadataCatalog()
    ]).then(function(pair) {
      var data = pair[0];
      ingestBootstrapPayload(data);
      if (verifyAgainstTargets) {
        var verified = {};
        for (var devId in verifyAgainstTargets) {
          var dev = state.deviceById[devId];
          var exp = verifyAgainstTargets[devId];
          if (!dev || !exp) continue;
          if (exp.room && valuesMatchSmart(dev.room || "Unassigned", exp.room)) {
            verified[devId + ":room:room"] = true;
          }
          if (exp.defaultState) {
            var wantDs = exp.defaultState === "__CLEAR__" ? "" : exp.defaultState;
            if (String(dev.defaultCurrentState || "").trim() === wantDs) {
              verified[devId + ":defaultState:defaultState"] = true;
            }
          }
          if (exp.attributes && dev.attributes) {
            for (var ak in exp.attributes) {
              if (dev.attributes[ak] && valuesEqual(dev.attributes[ak].value, exp.attributes[ak])) verified[devId + ":attr:" + ak] = true;
            }
          }
          if (exp.preferences && dev.preferences) {
            for (var pk in exp.preferences) {
              if (dev.preferences[pk] && valuesEqual(dev.preferences[pk].value, exp.preferences[pk])) verified[devId + ":pref:" + pk] = true;
            }
          }
        }
        state.verifiedCells = verified;
        if (verifiedCellsTimer) clearTimeout(verifiedCellsTimer);
        verifiedCellsTimer = setTimeout(function() { verifiedCellsTimer = null; state.verifiedCells = {}; renderMatrix(); }, 6000);
      }
      renderMatrix();
      return true;
    }).catch(function(err) {
      if (rethrowOnErr) throw err;
      showInlineNotice("Reload failed: " + err.message, true);
      return false;
    });
  }

  function openCustomCommandModal() {
    var runBtn = el("runCustomCmdBtn");
    var runIcn = runBtn ? runBtn.querySelector(".p-button-icon") : null;
    var runLbl = runBtn ? runBtn.querySelector(".p-button-label") : null;
    var visible = getVisibleDevices();
    var targets = getSelectedDevicesInList(visible);
    if (targets.length === 0) {
      flashButtonStatus(runBtn, runIcn, runLbl, "Select devices first", "fa-triangle-exclamation", "Run Command", "fa-terminal", 1900);
      return;
    }
    var cmdCounts = {};
    var cmdSpecs = {};
    for (var i = 0; i < targets.length; i++) {
      var cmds = targets[i].commands || [];
      for (var c = 0; c < cmds.length; c++) {
        var cm = cmds[c];
        cmdCounts[cm.name] = (cmdCounts[cm.name] || 0) + 1;
        if (!cmdSpecs[cm.name] || (cm.parameters || []).length > (cmdSpecs[cm.name].parameters || []).length) cmdSpecs[cm.name] = cm;
      }
    }
    var names = Object.keys(cmdCounts).sort(byAlpha);
    if (names.length === 0) {
      flashButtonStatus(runBtn, runIcn, runLbl, "No commands on selected", "fa-triangle-exclamation", "Run Command", "fa-terminal", 1900);
      return;
    }
    var opts = "";
    for (var n = 0; n < names.length; n++) {
      var cn = names[n];
      opts += '<option value="' + esc(cn) + '">' + esc(cn) + " (" + cmdCounts[cn] + "/" + targets.length + " devices)</option>";
    }
    var html = '<div class="mb-3"><label class="block mb-1 font-semibold">Command (Sorted A&ndash;Z):</label><select id="modalCmdSelect" class="rc-pv-select w-full">' + opts + '</select></div><div id="modalCmdParamsArea"></div><div id="modalCmdErrMsg" class="text-sm hbu-inline-notice-err mt-2" style="display:none;"></div>';
    openModal(
      "Run Command on " + targets.length + " Checked Device(s)",
      html,
      '<button type="button" class="p-button p-component p-button-text p-button-rounded px-3" id="cmdCancelBtn"><span class="p-button-label">Cancel</span></button><button type="button" class="p-button p-component p-button-primary p-button-rounded px-3" id="cmdExecBtn"><span id="cmdExecBtnIcon" class="p-button-icon p-button-icon-left fa-regular fa-play"></span><span id="cmdExecBtnLbl" class="p-button-label">Execute Command</span></button>'
    );
    if (window.initHubitatPrimeDropdowns) window.initHubitatPrimeDropdowns(el("rcMatrixDialogBody"));

    function renderParamsForSelected() {
      var chosen = el("modalCmdSelect").value;
      var pList = (cmdSpecs[chosen] && cmdSpecs[chosen].parameters) || [];
      if (pList.length === 0) {
        el("modalCmdParamsArea").innerHTML = '<div class="text-sm text-600">No parameters required for <code>' + esc(chosen) + "()</code>.</div>";
        return;
      }
      var ph = "";
      for (var p = 0; p < pList.length; p++) {
        var pm = pList[p];
        ph += '<div class="mb-2"><label class="block mb-1 font-semibold">' + esc(pm.name || ("arg" + (p + 1))) + " (" + esc(pm.type || "STRING") + ")</label>";
        if (Array.isArray(pm.constraints) && pm.constraints.length > 0) {
          var sortedCons = pm.constraints.slice().sort(byAlpha);
          ph += '<select class="rc-pv-select w-full modal-cmd-arg">';
          for (var k = 0; k < sortedCons.length; k++) ph += '<option value="' + esc(sortedCons[k]) + '">' + esc(sortedCons[k]) + "</option>";
          ph += "</select>";
        } else {
          var it = (pm.type === "NUMBER" || pm.type === "DECIMAL") ? "number" : "text";
          ph += '<input type="' + it + '" class="p-inputtext p-component border-round-3xl w-full modal-cmd-arg" placeholder="' + esc(pm.description || pm.type || "") + '">';
        }
        ph += "</div>";
      }
      el("modalCmdParamsArea").innerHTML = ph;
      if (window.initHubitatPrimeDropdowns) window.initHubitatPrimeDropdowns(el("modalCmdParamsArea"));
    }

    el("modalCmdSelect").addEventListener("change", renderParamsForSelected);
    renderParamsForSelected();
    el("cmdCancelBtn").addEventListener("click", function(ev) { ev.preventDefault(); closeModal(); });
    el("cmdExecBtn").addEventListener("click", function(ev) {
      ev.preventDefault();
      var execBtn = el("cmdExecBtn");
      var execIcn = el("cmdExecBtnIcon");
      var execLbl = el("cmdExecBtnLbl");
      var errEl = el("modalCmdErrMsg");
      if (execBtn && execBtn.disabled) return;
      if (errEl) errEl.style.display = "none";
      var chosen = el("modalCmdSelect").value;
      var argEls = el("modalCmdParamsArea").querySelectorAll(".modal-cmd-arg");
      var args = [];
      for (var a = 0; a < argEls.length; a++) args.push(argEls[a].value);
      if (execBtn) execBtn.disabled = true;
      if (execIcn) execIcn.className = "p-button-icon p-button-icon-left fa-regular fa-spinner fa-spin";
      var cmdSucceeded = 0;
      var cmdStepDelay = Math.max(0, Math.min(Number(state.defaultPacingMs !== undefined ? state.defaultPacingMs : 75), 500));
      function runNextCmdStep(idx) {
        if (el("deviceMatrixCard") === null || !document.body.contains(el("deviceMatrixCard"))) return;
        if (execLbl) execLbl.textContent = "Executing " + (idx + 1) + "/" + targets.length + "...";
        var isFinal = (idx + 1 >= targets.length);
        apiPost("/api/bulk/command", {
          command: chosen,
          deviceIds: [targets[idx].id],
          args: args,
          silentBatchStep: !isFinal
        }).then(function(res) {
          if (res && res.succeeded > 0) cmdSucceeded += res.succeeded;
        }).catch(function(err) {
          if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Custom command step failed:", err && err.message ? err.message : err);
        }).then(function() {
          if (idx + 1 < targets.length) {
            setTimeout(function() { runNextCmdStep(idx + 1); }, cmdStepDelay);
          } else {
            closeModal();
            flashButtonStatus(runBtn, runIcn, runLbl, "Executed (" + cmdSucceeded + "/" + targets.length + ")", "fa-check", "Run Command", "fa-terminal", 2200);
            setTimeout(function() { reloadBootstrapData(true); }, 1300);
          }
        });
      }
      runNextCmdStep(0);
    });
  }

''' + "\n" + '''
  function ingestBootstrapPayload(data) {
    var prevTotalCount = state.devices.length;
    var prevSelectedCount = getAllSelectedDeviceIds().length;
    var wasAllChecked = !state.hasInitializedSelection || (prevTotalCount > 0 && prevSelectedCount === prevTotalCount);

    if (typeof data.defaultPacingMs === "number" && !isNaN(data.defaultPacingMs)) {
      state.defaultPacingMs = Math.max(0, Math.min(data.defaultPacingMs, 500));
    }
    state.schema = data.schema || { attributeColumns: [], preferenceColumns: [] };
    var attrUnitByKey = {};
    var aCols = state.schema.attributeColumns || [];
    for (var ac = 0; ac < aCols.length; ac++) {
      if (aCols[ac] && aCols[ac].key) attrUnitByKey[aCols[ac].key] = aCols[ac].unit || "";
    }
    var prefTypeByKey = {};
    var pCols = state.schema.preferenceColumns || [];
    for (var pc = 0; pc < pCols.length; pc++) {
      if (pCols[pc] && pCols[pc].key) prefTypeByKey[pCols[pc].key] = pCols[pc].type || "text";
    }
    var drvCat = data.driverCatalog || {};

    var rawDevs = Array.isArray(data.devices) ? data.devices : [];
    for (var rIdx = 0; rIdx < rawDevs.length; rIdx++) {
      var rd = rawDevs[rIdx];
      var dMeta = (rd.driverKey && drvCat[rd.driverKey]) ? drvCat[rd.driverKey] : null;
      if (!Array.isArray(rd.capabilities)) rd.capabilities = (dMeta && Array.isArray(dMeta.capabilities)) ? dMeta.capabilities : [];
      if (!Array.isArray(rd.commands)) rd.commands = (dMeta && Array.isArray(dMeta.commands)) ? dMeta.commands : [];
      if (!Array.isArray(rd.stateAttrs)) rd.stateAttrs = (dMeta && Array.isArray(dMeta.stateAttrs)) ? dMeta.stateAttrs : [];
      if (state.hubDefaultStates && Object.prototype.hasOwnProperty.call(state.hubDefaultStates, String(rd.id))) {
        rd.defaultCurrentState = state.hubDefaultStates[String(rd.id)];
      } else {
        rd.defaultCurrentState = String(rd.defaultCurrentState || "").trim();
      }
      if (rd.attributes && typeof rd.attributes === "object") {
        var normAttrs = {};
        for (var ak in rd.attributes) {
          if (!Object.prototype.hasOwnProperty.call(rd.attributes, ak)) continue;
          var acell = rd.attributes[ak];
          if (acell && typeof acell === "object" && acell.writable === undefined && Object.prototype.hasOwnProperty.call(acell, "v")) {
            normAttrs[ak] = { value: acell.v, unit: acell.u || attrUnitByKey[ak] || "", writable: true };
          } else {
            normAttrs[ak] = acell;
          }
        }
        rd.attributes = normAttrs;
      }
      if (rd.preferences && typeof rd.preferences === "object") {
        var normPrefs = {};
        for (var pk in rd.preferences) {
          if (!Object.prototype.hasOwnProperty.call(rd.preferences, pk)) continue;
          var pcell = rd.preferences[pk];
          if (pcell && typeof pcell === "object" && Object.prototype.hasOwnProperty.call(pcell, "v")) {
            normPrefs[pk] = { value: pcell.v, type: prefTypeByKey[pk] || "text", nativeKey: pcell.k || pk };
          } else {
            normPrefs[pk] = { value: pcell, type: prefTypeByKey[pk] || "text", nativeKey: pk };
          }
        }
        rd.preferences = normPrefs;
      }
    }

    state.devices = rawDevs;
    state.deviceById = {};
    for (var i = 0; i < state.devices.length; i++) state.deviceById[state.devices[i].id] = state.devices[i];
    state.filtersMeta = data.filters || { rooms: [], drivers: [], protocols: [], capabilities: [] };
    state.syncedDriverVersions = data.syncedDriverVersions || {};
    state.undoHistory = Array.isArray(data.undoHistory) ? data.undoHistory : [];

    for (var sid in state.selectedIds) {
      if (!state.deviceById[sid]) {
        delete state.selectedIds[sid];
      }
    }
    if ((!state.hasInitializedSelection || wasAllChecked) && state.devices.length > 0) {
      state.hasInitializedSelection = true;
      for (var d = 0; d < state.devices.length; d++) {
        state.selectedIds[state.devices[d].id] = true;
      }
    }
    populateFilterDropdowns();
  }

  function bindEvents() {
    if (window._hbuMatrixSpaCleanup) {
      try { window._hbuMatrixSpaCleanup(); } catch (eClean) {}
    }

    ["topGearConfigBtn", "openConfigPageBtn"].forEach(function(bid) {
      var b = el(bid);
      if (b) {
        b.addEventListener("click", function(ev) { ev.preventDefault(); ev.stopPropagation(); openNativeConfigPage(); });
        b.addEventListener("keydown", function(ev) {
          if (ev.key === "Enter" || ev.key === " ") { ev.preventDefault(); ev.stopPropagation(); openNativeConfigPage(); }
        });
      }
    });

    var rootCardEl = el("deviceMatrixCard");
    var roBox = el("readOnlyDevicesListBox");
    function remeasureMatrixHeaderOffsets() {
      var tEl = el("matrixTable");
      if (!tEl) return;
      var r1 = el("matrixThead") ? el("matrixThead").querySelector("tr.hbu-col-hdr-row") : null;
      if (r1 && r1.offsetHeight) tEl.style.setProperty("--hbu-hdr-r1-h", r1.offsetHeight + "px");
      var cHdr = tEl.querySelector("th.hbu-sticky-chk");
      if (cHdr && cHdr.offsetWidth) tEl.style.setProperty("--hbu-chk-w", cHdr.offsetWidth + "px");
    }
    ["readOnlyDevicesAccordion", "deviceMatrixCard", "advancedAccordion", "undoHistoryAccordion"].forEach(function(aid) {
      var aEl = el(aid);
      if (aEl) aEl.addEventListener("toggle", function() {
        setTimeout(function() {
          if (aid === "deviceMatrixCard" && aEl.open) remeasureMatrixHeaderOffsets();
          syncMatrixMaxHeight();
        }, 0);
      });
    });
    function onWindowResizeSpaSafe() {
      if (rootCardEl && !document.body.contains(rootCardEl)) {
        if (window._hbuMatrixSpaCleanup) window._hbuMatrixSpaCleanup();
        return;
      }
      if (rootCardEl && rootCardEl.open) remeasureMatrixHeaderOffsets();
      syncMatrixMaxHeight();
    }
    window.addEventListener("resize", onWindowResizeSpaSafe);
    if (roBox) {
      roBox.addEventListener("click", function(ev) {
        var th = ev.target && ev.target.closest ? ev.target.closest("th[data-ro-sort]") : null;
        if (!th) return;
        ev.preventDefault();
        var col = th.getAttribute("data-ro-sort");
        if (state.roSortCol === col) {
          state.roSortDir = (state.roSortDir === 1) ? -1 : 1;
        } else {
          state.roSortCol = col;
          state.roSortDir = 1;
        }
        renderReadOnlyDevicesList();
      });
    }

    // Isolate all embedded UI2 cards from Hubitat's outer <form> submitOnChange / button handlers
    ["deviceMatrixCard", "advancedAccordion", "undoHistoryAccordion", "rcMatrixDialog"].forEach(function(cid) {
      var box = el(cid);
      if (box) {
        box.addEventListener("keydown", function(ev) {
          if (ev.key === "Enter" && ev.target && ev.target.tagName === "INPUT") {
            ev.preventDefault();
            ev.stopPropagation();
          }
        });
        box.addEventListener("change", function(ev) { ev.stopPropagation(); });
        box.addEventListener("input", function(ev) { ev.stopPropagation(); });
        box.addEventListener("submit", function(ev) { ev.preventDefault(); ev.stopPropagation(); });
        box.addEventListener("click", function(ev) {
          var t = ev.target;
          if (t && t.closest && t.closest(".rc-help-trigger")) return;
          if (window.hideRcHelpPortal) window.hideRcHelpPortal();
          if (t && t.closest && t.closest("button, input, select, th[data-sort-col], th[data-ro-sort], td[data-copy-dev], td[data-copy-cell-dev]")) {
            ev.stopPropagation();
          }
        });
      }
    });

    var preDlg = rootCardEl && rootCardEl.parentElement ? rootCardEl.parentElement.querySelector("#rcMatrixDialog") : el("rcMatrixDialog");
    Array.prototype.slice.call(document.querySelectorAll("body > #rcMatrixDialog")).forEach(function(oldDlg) {
      if (oldDlg !== preDlg && oldDlg.parentNode) oldDlg.parentNode.removeChild(oldDlg);
    });
    if (preDlg && preDlg.parentElement !== document.body) document.body.appendChild(preDlg);
    el("rcMatrixDialogCloseBtn").addEventListener("click", function(ev) {
      ev.preventDefault();
      ev.stopPropagation();
      closeModal();
    });
    el("rcMatrixDialog").addEventListener("click", function(ev) {
      if (ev.target === el("rcMatrixDialog")) {
        ev.preventDefault();
        ev.stopPropagation();
        closeModal();
      }
    });
    function onDocKeydownSpaSafe(ev) {
      if (rootCardEl && !document.body.contains(rootCardEl)) {
        if (window._hbuMatrixSpaCleanup) window._hbuMatrixSpaCleanup();
        return;
      }
      if (ev.key === "Escape") closeModal();
    }
    document.addEventListener("keydown", onDocKeydownSpaSafe);

    var hdrInputDebounceTimer = null;
    var spaBodyObs = null;
    if (document.body && rootCardEl && typeof MutationObserver === "function") {
      spaBodyObs = new MutationObserver(function() {
        if (!document.body.contains(rootCardEl)) {
          if (window._hbuMatrixSpaCleanup) window._hbuMatrixSpaCleanup();
        }
      });
      spaBodyObs.observe(document.body, { childList: true, subtree: true });
    }

    window._hbuMatrixSpaCleanup = function() {
      if (spaBodyObs) {
        try { spaBodyObs.disconnect(); } catch (eObs) {}
        spaBodyObs = null;
      }
      window.removeEventListener("resize", onWindowResizeSpaSafe);
      document.removeEventListener("keydown", onDocKeydownSpaSafe);
      if (window.hideRcHelpPortal) window.hideRcHelpPortal();
      if (inlineNoticeTimer) { clearTimeout(inlineNoticeTimer); inlineNoticeTimer = null; }
      if (verifiedCellsTimer) { clearTimeout(verifiedCellsTimer); verifiedCellsTimer = null; }
      if (hdrInputDebounceTimer) { clearTimeout(hdrInputDebounceTimer); hdrInputDebounceTimer = null; }
      if (preDlg && preDlg.parentNode === document.body) preDlg.parentNode.removeChild(preDlg);
      Array.prototype.slice.call(document.querySelectorAll("body > .p-dropdown-panel")).forEach(function(p) {
        if (!p._pvOwnerSelect || !document.body.contains(p._pvOwnerSelect)) {
          if (p.parentNode) p.parentNode.removeChild(p);
        }
      });
      window._hbuMatrixSpaCleanup = null;
    };
''' + "\n" + '''
    var sumCtrls = el("hbuSummaryControls");
    if (sumCtrls) {
      sumCtrls.addEventListener("click", function(ev) { ev.preventDefault(); ev.stopPropagation(); });
      sumCtrls.addEventListener("keydown", function(ev) {
        if (ev.key === " " || ev.key === "Enter") ev.stopPropagation();
      });
    }

    function switchFieldViewMode(nextView) {
      var v = nextView || "attrs";
      state.filters.fieldView = v;
      if ((v === "attrs" || v === "rooms") && state.sortCol.indexOf("pref:") === 0) { state.sortCol = "id:device"; state.sortDir = 1; }
      if ((v === "prefs" || v === "rooms") && state.sortCol.indexOf("attr:") === 0) { state.sortCol = "id:device"; state.sortDir = 1; }
      var selEl = el("fieldViewFilter");
      if (selEl) {
        selEl.value = v;
        if (selEl._pvSync) selEl._pvSync();
      }
      renderMatrix();
    }

    if (rootCardEl) {
      rootCardEl.addEventListener("click", function(ev) {
        var swBtn = ev.target && ev.target.closest ? ev.target.closest("button[data-switch-field-view]") : null;
        if (!swBtn) return;
        ev.preventDefault();
        ev.stopPropagation();
        switchFieldViewMode(swBtn.getAttribute("data-switch-field-view") || "rooms");
      });
    }

    var fvEl = el("fieldViewFilter");
    if (fvEl) {
      fvEl.addEventListener("change", function() {
        switchFieldViewMode(this.value);
      });
    }

    el("resetFiltersBtn").addEventListener("click", function(ev) {
      ev.preventDefault();
      ev.stopPropagation();
      var keepView = (state.filters && state.filters.fieldView) ? state.filters.fieldView : "attrs";
      state.filters = { search: "", fieldView: keepView, selectedOnly: false, category: "", room: "", defaultState: "", capability: "", driver: "", protocol: "", colFilters: {} };
      if (el("fieldViewFilter")) {
        el("fieldViewFilter").value = keepView;
        if (el("fieldViewFilter")._pvSync) el("fieldViewFilter")._pvSync();
      }
      renderMatrix();
    });

    var fv = (state.filters && state.filters.fieldView) || "attrs";
    if (el("legendAttrDotWrap")) el("legendAttrDotWrap").style.display = (fv === "attrs" || fv === "both") ? "inline-flex" : "none";
    if (el("legendPrefDotWrap")) el("legendPrefDotWrap").style.display = (fv === "prefs" || fv === "both") ? "inline-flex" : "none";

    var rareBtn = el("toggleRareColsBtn");
    if (rareBtn) {
      rareBtn.addEventListener("click", function(ev) {
        ev.preventDefault();
        state.showRareColumns = !state.showRareColumns;
        renderMatrix();
      });
    }

    el("refreshStateBtn").addEventListener("click", function(ev) {
      ev.preventDefault();
      ev.stopPropagation();
      var rBtn = el("refreshStateBtn");
      var rWrap = el("refreshStateBtnWrap");
      var rIcn = el("refreshStateBtnIcon");
      var rLbl = el("refreshStateBtnLabel");
      var rOrigTip = "Instant database read of latest stored attribute and preference values (zero radio traffic)";
      if (!rBtn || rBtn.disabled) return;
      if (rBtn._hbuFlashTimer) clearTimeout(rBtn._hbuFlashTimer);
      rBtn.disabled = true;
      rBtn.title = "Reloading latest stored attribute and preference values...";
      if (rWrap) { rWrap.classList.add("is-disabled-wrap"); rWrap.title = rBtn.title; }
      if (rIcn) rIcn.className = "p-button-icon p-button-icon-left fa-regular fa-spinner fa-spin";
      if (rLbl) rLbl.textContent = "Reloading...";
      syncLocalHubDriverSchemas().then(function() {
        return reloadBootstrapData(true, null, true);
      }).then(function() {
        rBtn.disabled = false;
        rBtn.title = rOrigTip;
        if (rWrap) { rWrap.classList.remove("is-disabled-wrap"); rWrap.title = rOrigTip; }
        flashButtonStatus(rBtn, rIcn, rLbl, "Reloaded", "fa-check", "Reload", "fa-arrows-rotate", 1500);
      }).catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Reload failed:", err && err.message ? err.message : err);
        rBtn.disabled = false;
        rBtn.title = rOrigTip;
        if (rWrap) { rWrap.classList.remove("is-disabled-wrap"); rWrap.title = rOrigTip; }
        flashButtonStatus(rBtn, rIcn, rLbl, "Reload failed", "fa-triangle-exclamation", "Reload", "fa-arrows-rotate", 2200);
      });
    });
    el("pollHardwareBtn").addEventListener("click", function(ev) {
      ev.preventDefault();
      ev.stopPropagation();
      var pBtn = el("pollHardwareBtn");
      var pWrap = el("pollHardwareBtnWrap");
      var pIcn = el("pollHardwareBtnIcon");
      var pLbl = el("pollHardwareBtnLabel");
      var pOrigTip = "Send over-the-air refresh() radio commands to checked devices (opens confirmation dialog)";
      if (pBtn && pBtn.disabled) return;
      var vis = getVisibleDevices();
      var sel = getSelectedDevicesInList(vis);
      var targets = sel.length > 0 ? sel : vis;
      if (targets.length === 0) {
        flashButtonStatus(pBtn, pIcn, pLbl, "No devices to poll", "fa-triangle-exclamation", "Poll Hardware", "fa-satellite-dish", 1900);
        return;
      }
      var refreshable = [];
      for (var i = 0; i < targets.length; i++) {
        var td = targets[i];
        var hasRef = (td.capabilities && td.capabilities.indexOf("Refresh") >= 0);
        if (!hasRef && Array.isArray(td.commands)) {
          for (var c = 0; c < td.commands.length; c++) {
            if (td.commands[c] && td.commands[c].name === "refresh") { hasRef = true; break; }
          }
        }
        if (hasRef) refreshable.push(td);
      }
      var targetDesc = sel.length > 0 ? (sel.length + " selected device" + (sel.length === 1 ? "" : "s")) : (vis.length + " visible editable device" + (vis.length === 1 ? "" : "s"));
      var bodyHtml = '<div class="flex align-items-start gap-3 mb-3">' +
        '<div class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem p-tag p-tag-warning" aria-hidden="true"><i class="fa-regular fa-satellite-dish text-xl"></i></div>' +
        '<div class="text-sm text-700 line-height-3">' +
          '<p class="m-0 mb-2">Send a paced over-the-air <code>refresh()</code> radio command across <strong>' + esc(targetDesc) + "</strong> (<strong>" + refreshable.length + "</strong> support <code>Refresh</code>) and reload their latest readings into the matrix.</p>" +
          '<p class="m-0"><strong class="text-900">Consequences:</strong> Unlike <strong>Reload</strong> (which reads Hubitat&rsquo;s database instantly with zero wireless traffic), polling hardware generates burst Zigbee, Z-Wave, or Matter mesh traffic that can temporarily delay normal automations or drop packets on busy networks. Sleepy battery-powered sensors usually ignore <code>refresh()</code> until their next scheduled wake-up, and frequent polling on listening battery devices reduces battery life.</p>' +
        "</div>" +
      "</div>";
      var pollDis = (refreshable.length === 0);
      var pollTip = pollDis
        ? "None of the targeted devices expose capability Refresh or refresh()"
        : ("Send paced refresh() commands to " + refreshable.length + " device" + (refreshable.length === 1 ? "" : "s"));
      var footHtml = '<button type="button" class="p-button p-component p-button-text p-button-rounded px-3" id="pollCancelModalBtn"><span class="p-button-label">Cancel</span></button>' +
        '<span id="pollConfirmModalBtnWrap" class="hbu-btn-tip-wrap' + (pollDis ? " is-disabled-wrap" : "") + '" title="' + esc(pollTip) + '">' +
        '<button type="button" class="p-button p-component p-button-primary p-button-rounded px-3" id="pollConfirmModalBtn"' + (pollDis ? " disabled" : "") + ' title="' + esc(pollTip) + '"><span class="p-button-icon p-button-icon-left fa-regular fa-satellite-dish"></span><span class="p-button-label">Poll Hardware (' + refreshable.length + ")</span></button></span>";
      openModal("Poll Hardware", bodyHtml, footHtml, false);
      var pCan = el("pollCancelModalBtn");
      if (pCan) pCan.addEventListener("click", function(e2) { e2.preventDefault(); e2.stopPropagation(); closeModal(); });
      var pCon = el("pollConfirmModalBtn");
      if (pCon) {
        pCon.addEventListener("click", function(e2) {
          e2.preventDefault();
          e2.stopPropagation();
          if (pollDis || pCon.disabled) return;
          var pollIds = refreshable.map(function(d) { return d.id; });
          closeModal();
          if (pBtn) {
            if (pBtn._hbuFlashTimer) clearTimeout(pBtn._hbuFlashTimer);
            pBtn.disabled = true;
            pBtn.title = "Hardware polling in progress...";
          }
          if (pWrap) { pWrap.classList.add("is-disabled-wrap"); pWrap.title = "Hardware polling in progress..."; }
          if (pIcn) pIcn.className = "p-button-icon p-button-icon-left fa-regular fa-spinner fa-spin";
          var polledTotal = 0;
          var pollDelay = Math.max(0, Math.min(Number(state.defaultPacingMs !== undefined ? state.defaultPacingMs : 75), 500));
          function runNextPollStep(idx) {
            if (!rootCardEl || !document.body.contains(rootCardEl)) return;
            if (pLbl) pLbl.textContent = "Polling " + (idx + 1) + "/" + pollIds.length + "...";
            apiPost("/api/devices/refresh", { deviceIds: [pollIds[idx]] }).then(function(res) {
              if (res && res.refreshedCount) polledTotal += res.refreshedCount;
            }).catch(function(err) {
              if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Poll step failed:", err && err.message ? err.message : err);
            }).then(function() {
              if (idx + 1 < pollIds.length) {
                setTimeout(function() { runNextPollStep(idx + 1); }, pollDelay);
              } else {
                if (pLbl) pLbl.textContent = "Reloading...";
                setTimeout(function() {
                  reloadBootstrapData(true, null, true).then(function() {
                    if (pBtn) { pBtn.disabled = false; pBtn.title = pOrigTip; }
                    if (pWrap) { pWrap.classList.remove("is-disabled-wrap"); pWrap.title = pOrigTip; }
                    flashButtonStatus(pBtn, pIcn, pLbl, "Polled (" + polledTotal + ")", "fa-check", "Poll Hardware", "fa-satellite-dish", 2000);
                  }).catch(function(err) {
                    if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Post-poll reload failed:", err && err.message ? err.message : err);
                    if (pBtn) { pBtn.disabled = false; pBtn.title = pOrigTip; }
                    if (pWrap) { pWrap.classList.remove("is-disabled-wrap"); pWrap.title = pOrigTip; }
                    flashButtonStatus(pBtn, pIcn, pLbl, "Reload failed", "fa-triangle-exclamation", "Poll Hardware", "fa-satellite-dish", 2200);
                  });
                }, 1200);
              }
            });
          }
          runNextPollStep(0);
        });
      }
    });
    el("runCustomCmdBtn").addEventListener("click", function(ev) { ev.preventDefault(); openCustomCommandModal(); });

    el("undoHistoryAccordion").addEventListener("click", function(ev) {
      var ub = ev.target.closest("button[data-undo-id]");
      if (!ub || ub.disabled) return;
      ev.preventDefault();
      var uIcn = ub.querySelector(".p-button-icon");
      var uLbl = ub.querySelector(".p-button-label");
      ub.disabled = true;
      if (uIcn) uIcn.className = "p-button-icon p-button-icon-left fa-regular fa-spinner fa-spin";
      if (uLbl) uLbl.textContent = "Restoring...";
      var snapId = ub.getAttribute("data-undo-id");
      apiPost("/api/undo/rollback", { id: snapId, planOnly: true }).then(function(planRes) {
        var restoreList = (planRes && Array.isArray(planRes.restoreChanges)) ? planRes.restoreChanges : [];
        if (restoreList.length === 0) {
          state.undoHistory = (planRes && planRes.undoHistory) || state.undoHistory;
          if (uIcn) uIcn.className = "p-button-icon p-button-icon-left fa-regular fa-check";
          if (uLbl) uLbl.textContent = "Restored";
          setTimeout(function() { renderAccordionsLists(); reloadBootstrapData(true); }, 900);
          return;
        }
        var undoDelay = Math.max(0, Math.min(Number(state.defaultPacingMs !== undefined ? state.defaultPacingMs : 75), 500));
        function runNextUndoStep(idx) {
          if (!rootCardEl || !document.body.contains(rootCardEl)) return;
          if (uLbl) uLbl.textContent = "Restoring " + (idx + 1) + "/" + restoreList.length + "...";
          var isFinalUndo = (idx + 1 >= restoreList.length);
          apiPost("/api/bulk/apply", {
            dryRun: false,
            skipUndo: true,
            silentBatchStep: !isFinalUndo,
            summary: "Rolled back Undo Snapshot '" + (planRes.summary || snapId) + "' across " + restoreList.length + " device(s)",
            changes: [restoreList[idx]]
          }).then(function(stepRes) {
            if (stepRes && Array.isArray(stepRes.undoHistory)) state.undoHistory = stepRes.undoHistory;
            return syncDeviceHardwareAndRoom(restoreList[idx].deviceId, restoreList[idx]);
          }).catch(function(err) {
            if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Undo restore step failed:", err && err.message ? err.message : err);
          }).then(function() {
            if (idx + 1 < restoreList.length) {
              setTimeout(function() { runNextUndoStep(idx + 1); }, undoDelay);
            } else {
              if (uIcn) uIcn.className = "p-button-icon p-button-icon-left fa-regular fa-check";
              if (uLbl) uLbl.textContent = "Restored";
              setTimeout(function() {
                renderAccordionsLists();
                reloadBootstrapData(true);
              }, 1100);
            }
          });
        }
        runNextUndoStep(0);
      }).catch(function(err) {
        if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Undo rollback failed:", err && err.message ? err.message : err);
        ub.disabled = false;
        flashButtonStatus(ub, uIcn, uLbl, "Restore failed", "fa-triangle-exclamation", "Restore", "fa-rotate-left", 2200);
      });
    });

    el("matrixThead").addEventListener("input", function(ev) {
      var t = ev.target;
      if (!t) return;
      if (t.id === "hdrSearchInput") {
        state.filters.search = t.value;
        if (hdrInputDebounceTimer) clearTimeout(hdrInputDebounceTimer);
        hdrInputDebounceTimer = setTimeout(function() { hdrInputDebounceTimer = null; renderMatrix(); }, 90);
        return;
      }
      var colTok = t.getAttribute("data-col-flt-in");
      if (colTok) {
        setColFilter(colTok, t.value);
        if (hdrInputDebounceTimer) clearTimeout(hdrInputDebounceTimer);
        hdrInputDebounceTimer = setTimeout(function() { hdrInputDebounceTimer = null; renderMatrix(); }, 90);
      }
    });

    el("matrixThead").addEventListener("change", function(ev) {
      var t = ev.target;
      if (!t) return;
      if (t.id === "hdrSelectAllChk") {
        var vis = getVisibleDevices();
        for (var i = 0; i < vis.length; i++) {
          if (t.checked) state.selectedIds[vis[i].id] = true;
          else delete state.selectedIds[vis[i].id];
        }
        renderMatrix();
        return;
      }
      var hdrFltKey = t.getAttribute("data-hdr-filter");
      if (hdrFltKey) {
        state.filters[hdrFltKey] = t.value;
        renderMatrix();
        return;
      }
      var colSelTok = t.getAttribute("data-col-flt-sel");
      if (colSelTok) {
        setColFilter(colSelTok, t.value);
        renderMatrix();
      }
    });

    el("matrixThead").addEventListener("click", function(ev) {
      var t = ev.target;
      if (!t) return;
      if (t.id === "hdrSelectAllChk") return;
      var selBtn = t.closest && t.closest("#hdrSelectedOnlyBtn");
      if (selBtn) {
        ev.preventDefault();
        state.filters.selectedOnly = !state.filters.selectedOnly;
        renderMatrix();
        return;
      }
      var clrBtn = t.closest && t.closest("#hdrClearSearchBtn");
      if (clrBtn) {
        ev.preventDefault();
        state.filters.search = "";
        renderMatrix();
        var sIn = el("hdrSearchInput");
        if (sIn && sIn.focus) sIn.focus();
        return;
      }
      if (t.closest && t.closest("tr.hbu-col-flt-row")) return;
      var th = t.closest("th[data-sort-col]");
      if (!th) return;
      ev.preventDefault();
      var col = th.getAttribute("data-sort-col");
      if (state.sortCol === col) {
        state.sortDir = (state.sortDir === 1) ? -1 : 1;
      } else {
        state.sortCol = col;
        state.sortDir = 1;
      }
      renderMatrix();
    });

    el("matrixTbody").addEventListener("click", function(ev) {
      var chk = ev.target.closest("input.hbu-row-chk");
      if (chk) {
        var cid = chk.getAttribute("data-dev-id");
        if (ev.shiftKey && state.lastClickedId) {
          var vis = getVisibleDevices();
          var idxA = -1, idxB = -1;
          for (var i = 0; i < vis.length; i++) {
            if (vis[i].id === state.lastClickedId) idxA = i;
            if (vis[i].id === cid) idxB = i;
          }
          if (idxA >= 0 && idxB >= 0) {
            var lo = Math.min(idxA, idxB), hi = Math.max(idxA, idxB);
            for (var k = lo; k <= hi; k++) {
              if (chk.checked) state.selectedIds[vis[k].id] = true;
              else delete state.selectedIds[vis[k].id];
            }
          }
        } else {
          if (chk.checked) state.selectedIds[cid] = true;
          else delete state.selectedIds[cid];
        }
        state.lastClickedId = cid;
        renderMatrix();
        return;
      }

      var copyDevTd = ev.target.closest("td[data-copy-dev]");
      if (copyDevTd) {
        ev.preventDefault();
        copyDeviceToBulkDraft(copyDevTd.getAttribute("data-copy-dev"));
        return;
      }

      var copyCellTd = ev.target.closest("td[data-copy-cell-dev]");
      if (copyCellTd) {
        ev.preventDefault();
        copySingleCellToBulkDraft(
          copyCellTd.getAttribute("data-copy-cell-dev"),
          copyCellTd.getAttribute("data-copy-cell-kind"),
          copyCellTd.getAttribute("data-copy-cell-key")
        );
      }
    });

    function handleTfootFieldEdit(ev) {
      var t = ev.target;
      if (!t) return;
      var kind = t.getAttribute("data-bulk-kind");
      var key = t.getAttribute("data-bulk-key");
      if (!kind || !key) return;
      setBulkDraftField(kind, key, t.value);
      t.classList.toggle("is-filled", !isEmptyVal(t.value));
      if (t.getAttribute("data-numeric") === "1") {
        var bErr = checkNumericBoundsError(t.value, t.getAttribute("data-min"), t.getAttribute("data-max"), t.getAttribute("data-unit") || "");
        t.classList.toggle("is-invalid", Boolean(bErr));
      }
      if (t._pvSync) t._pvSync();
      syncBulkDraftIndicatorsOnly();
    }

    el("matrixTfoot").addEventListener("input", handleTfootFieldEdit);
    el("matrixTfoot").addEventListener("change", handleTfootFieldEdit);
    el("matrixTfoot").addEventListener("click", function(ev) {
      var updBtn = ev.target.closest("#bulkUpdateBtn");
      if (updBtn) {
        ev.preventDefault();
        openReviewBulkUpdateModal();
        return;
      }
      var clrBtn = ev.target.closest("#clearBulkDraftBtn");
      if (clrBtn) {
        ev.preventDefault();
        clearBulkDraft();
      }
    });
  }

  if (window.initHubitatPrimeDropdowns) window.initHubitatPrimeDropdowns(el("deviceMatrixCard"));
  bindEvents();

  var startPromise = (BOOT.inlinePoolSync && Number(BOOT.initialDevCnt || 0) === 0)
    ? seedInlineDeviceInputsAndCommit()
    : Promise.resolve(false);

  startPromise.then(function() {
    return apiGet("/api/bootstrap");
  }).then(function(data) {
    ingestBootstrapPayload(data);
    renderMatrix();
    Promise.all([loadHubRoomsCatalog(), loadHubDevicesMetadataCatalog()]).then(function(flags) {
      if (flags[0] || flags[1]) renderMatrix();
    });
    setTimeout(function() {
      syncLocalHubDriverSchemas();
      checkAndAutoAuthorizeMissingDevices();
    }, 120);
  }).catch(function(err) {
    var msg = "Failed to load devices: " + (err && err.message ? err.message : String(err));
    if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] " + msg);
    if (el("emptyMatrixState")) {
      el("emptyMatrixState").style.display = "block";
      el("emptyMatrixState").textContent = msg;
    }
    showInlineNotice(msg, true);
  });
'''
}