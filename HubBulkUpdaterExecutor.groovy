library(
    name: "HubBulkUpdaterExecutor",
    namespace: "rcHubBulkUpdater",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Non-Blocking Bulk Command Executor, Driver Preference Updater, and Size-Bounded Undo Snapshot Engine for Hub Bulk Updater."
)

// ============================================================================
// MESH-PACED BULK EXECUTOR & UNDO SNAPSHOTS
// ============================================================================

Integer getDefaultPacingMs() {
    def raw = settings?.defaultPacingMs
    if (raw == null || !raw.toString().trim().isInteger()) return 75
    int v = raw.toString().trim().toInteger()
    return Math.max(0, Math.min(v, 500))
}

List<Map> getUndoHistorySummaryList() {
    List rawList = (state?.undoHistory instanceof List) ? (List) state.undoHistory : []
    List<Map> out = []
    for (def item : rawList) {
        if (item instanceof Map) {
            Map m = (Map) item
            Map devMap = (m.devices instanceof Map) ? (Map) m.devices : [:]
            List<String> devNames = []
            Set<String> fieldSet = new LinkedHashSet<String>()
            for (Map.Entry de : devMap.entrySet()) {
                if (!(de.value instanceof Map)) continue
                Map ds = (Map) de.value
                String dn = (ds.displayName ?: "").toString().trim()
                if (dn && !devNames.contains(dn)) devNames.add(dn)
                if (ds.attributes instanceof Map) {
                    for (Object akObj : ((Map) ds.attributes).keySet()) {
                        String ak = (akObj ?: "").toString().trim()
                        if (ak && ak != "colorMode") fieldSet.add(ak)
                    }
                }
                if (ds.preferences instanceof Map) {
                    for (Object pkObj : ((Map) ds.preferences).keySet()) {
                        String pk = (pkObj ?: "").toString().trim()
                        if (pk) fieldSet.add(pk)
                    }
                }
                if (ds.room != null && ds.room.toString().trim() != "") {
                    fieldSet.add("Room")
                }
                if (ds.defaultCurrentState != null && ds.defaultCurrentState.toString().trim() != "") {
                    fieldSet.add("Default State")
                }
            }
            devNames.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
            List<String> fieldNames = new ArrayList<String>(fieldSet)
            fieldNames.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
            String devPreview = devNames.take(4).join(", ") + (devNames.size() > 4 ? " +${devNames.size() - 4} more" : "")
            String fldPreview = fieldNames.take(4).join(", ") + (fieldNames.size() > 4 ? " +${fieldNames.size() - 4} more" : "")
            out.add([
                id           : (m.id ?: "").toString(),
                createdAt    : m.createdAt ?: 0L,
                summary      : (m.summary ?: "Bulk update").toString(),
                deviceCount  : devMap.size(),
                devicePreview: devPreview,
                fieldPreview : fldPreview
            ])
        }
    }
    return out
}

private BigDecimal parseBigDecimalOrNull(def val) {
    if (val == null) return null
    if (val instanceof Number) return new BigDecimal(val.toString())
    String s = val.toString().trim()
    if (!s || !NUMERIC_LITERAL_PATTERN.matcher(s).matches()) return null
    try {
        return new BigDecimal(s)
    } catch (Exception ignored) {
        return null
    }
}

private Integer parseIntClamped(def val, Integer minVal = null, Integer maxVal = null) {
    BigDecimal bd = parseBigDecimalOrNull(val)
    if (bd == null) return null
    int iv = bd.setScale(0, BigDecimal.ROUND_HALF_UP).intValue()
    if (minVal != null && iv < minVal) iv = minVal
    if (maxVal != null && iv > maxVal) iv = maxVal
    return iv
}

List<Map> planDeviceOperations(def dev, Map changeSpec, Map<String, Map> cmdMap, Boolean runConfigureAfterPrefs) {
    List<Map> ops = []

    String stagedRoom = (changeSpec?.room ?: "").toString().trim()
    if (stagedRoom) {
        ops.add([
            kind   : "room",
            room   : stagedRoom,
            display: "setRoom('${stagedRoom}')"
        ])
    }

    String stagedDefState = (changeSpec?.defaultCurrentState ?: "").toString().trim()
    if (stagedDefState && (stagedDefState == "__CLEAR__" || (SAFE_PREF_KEY_PATTERN.matcher(stagedDefState).matches() && !SENSITIVE_ATTR_OR_PREF_PATTERN.matcher(stagedDefState).matches()))) {
        ops.add([
            kind               : "defaultCurrentState",
            defaultCurrentState: stagedDefState,
            display            : (stagedDefState == "__CLEAR__") ? "clearDefaultCurrentState()" : "setDefaultCurrentState('${stagedDefState}')"
        ])
    }

    Map<String, Object> stagedPrefs = (changeSpec?.preferences instanceof Map) ? new LinkedHashMap<String, Object>((Map) changeSpec.preferences) : [:]
    boolean anyPrefPlanned = false
    List<String> prefKeys = new ArrayList<String>(stagedPrefs.keySet())
    prefKeys.sort { a, b ->
        boolean gateA = GATE_PREF_KEY_PATTERN.matcher(a).matches()
        boolean gateB = GATE_PREF_KEY_PATTERN.matcher(b).matches()
        if (gateA != gateB) return gateA ? -1 : 1
        return a.compareToIgnoreCase(b)
    }
    for (String pk : prefKeys) {
        if (!pk || !SAFE_PREF_KEY_PATTERN.matcher(pk).matches() || SENSITIVE_ATTR_OR_PREF_PATTERN.matcher(pk).matches()) continue
        def rawVal = stagedPrefs.get(pk)
        if (rawVal == null || rawVal.toString().trim() == "") continue
        String declaredType = ""
        try { declaredType = (dev.getSettingType(pk) ?: "").toString().toLowerCase() } catch (Exception ignored) {}
        if (!declaredType) declaredType = lookupDiscoveredDriverPrefType(dev, pk)
        if (!declaredType) declaredType = inferPreferenceType(rawVal)
        ops.add([
            kind   : "preference",
            key    : pk,
            type   : declaredType,
            value  : rawVal,
            display: "updateSetting('${pk}', [type: '${declaredType}', value: ${rawVal}])"
        ])
        anyPrefPlanned = true
    }

    Map<String, Object> rawStagedAttrs = (changeSpec?.attributes instanceof Map) ? (Map) changeSpec.attributes : [:]
    Map<String, Object> stagedAttrs = new LinkedHashMap<String, Object>()
    for (Map.Entry entry : rawStagedAttrs.entrySet()) {
        if (entry.key != null && entry.value != null && entry.value.toString().trim() != "") {
            stagedAttrs.put(entry.key.toString(), entry.value)
        }
    }
    Set<String> handledAttrs = new HashSet<String>()

    String desiredSwitch = stagedAttrs.containsKey("switch") ? (stagedAttrs.get("switch")?.toString()?.trim()?.toLowerCase() ?: "") : ""
    boolean wantsExplicitOff = (desiredSwitch == "off")
    boolean wantsExplicitOn = (desiredSwitch == "on")

    // Smart Bulb Consolidation #1: Color Temperature + optional Level
    if (stagedAttrs.containsKey("colorTemperature") && cmdMap.containsKey("setColorTemperature")) {
        Integer ctVal = parseIntClamped(stagedAttrs.get("colorTemperature"), 1000, 12000)
        if (ctVal != null) {
            handledAttrs.add("colorTemperature")
            Map ctCmd = cmdMap.get("setColorTemperature")
            int paramCount = ((List) (ctCmd?.parameters ?: [])).size()
            if (!wantsExplicitOff && stagedAttrs.containsKey("level") && paramCount >= 2) {
                Integer lvlVal = parseIntClamped(stagedAttrs.get("level"), 0, 100)
                if (lvlVal != null) {
                    handledAttrs.add("level")
                    if (wantsExplicitOn && lvlVal > 0) handledAttrs.add("switch")
                    ops.add([kind: "command", command: "setColorTemperature", args: [ctVal, lvlVal], display: "setColorTemperature(${ctVal}, ${lvlVal})"])
                } else {
                    ops.add([kind: "command", command: "setColorTemperature", args: [ctVal], display: "setColorTemperature(${ctVal})"])
                }
            } else {
                ops.add([kind: "command", command: "setColorTemperature", args: [ctVal], display: "setColorTemperature(${ctVal})"])
            }
        }
    }

    // Smart Bulb Consolidation #2: Hue + Saturation (+ optional Level) via setColor(Map)
    boolean hasHue = stagedAttrs.containsKey("hue") && !handledAttrs.contains("hue")
    boolean hasSat = stagedAttrs.containsKey("saturation") && !handledAttrs.contains("saturation")
    if ((hasHue || hasSat) && cmdMap.containsKey("setColor") && (hasHue && hasSat || (!wantsExplicitOff && stagedAttrs.containsKey("level") && !handledAttrs.contains("level")))) {
        Integer hueVal = hasHue ? parseIntClamped(stagedAttrs.get("hue"), 0, 100) : parseIntClamped(dev.currentValue("hue"), 0, 100)
        Integer satVal = hasSat ? parseIntClamped(stagedAttrs.get("saturation"), 0, 100) : parseIntClamped(dev.currentValue("saturation"), 0, 100)
        if (hueVal != null && satVal != null) {
            Map colorMap = [hue: hueVal, saturation: satVal]
            if (hasHue) handledAttrs.add("hue")
            if (hasSat) handledAttrs.add("saturation")
            if (!wantsExplicitOff && stagedAttrs.containsKey("level") && !handledAttrs.contains("level")) {
                Integer lvlVal = parseIntClamped(stagedAttrs.get("level"), 0, 100)
                if (lvlVal != null) {
                    colorMap.level = lvlVal
                    handledAttrs.add("level")
                    if (wantsExplicitOn && lvlVal > 0) handledAttrs.add("switch")
                }
            } else {
                Integer curLvl = parseIntClamped(dev.currentValue("level"), 1, 100)
                if (curLvl != null) colorMap.level = curLvl
            }
            ops.add([kind: "command", command: "setColor", args: [colorMap], display: "setColor(${colorMap})"])
        }
    }

    // Remaining staged attributes sorted A-Z (with switch handled at the right order)
    List<String> attrKeys = new ArrayList<String>(stagedAttrs.keySet())
    attrKeys.sort { a, b -> a.compareToIgnoreCase(b) }
    for (String ak : attrKeys) {
        if (handledAttrs.contains(ak) || ak == "switch") continue
        def rawVal = stagedAttrs.get(ak)
        if (rawVal == null) continue

        switch (ak) {
            case "level":
                Integer lvl = parseIntClamped(rawVal, 0, 100)
                if (lvl != null) {
                    if (wantsExplicitOff && cmdMap.containsKey("presetLevel")) {
                        ops.add([kind: "command", command: "presetLevel", args: [lvl], display: "presetLevel(${lvl})"])
                    } else if (cmdMap.containsKey("setLevel")) {
                        ops.add([kind: "command", command: "setLevel", args: [lvl], display: "setLevel(${lvl})"])
                        if (wantsExplicitOn && lvl > 0) handledAttrs.add("switch")
                    }
                }
                break
            case "hue":
                Integer hv = parseIntClamped(rawVal, 0, 100)
                if (hv != null && cmdMap.containsKey("setHue")) {
                    ops.add([kind: "command", command: "setHue", args: [hv], display: "setHue(${hv})"])
                }
                break
            case "saturation":
                Integer sv = parseIntClamped(rawVal, 0, 100)
                if (sv != null && cmdMap.containsKey("setSaturation")) {
                    ops.add([kind: "command", command: "setSaturation", args: [sv], display: "setSaturation(${sv})"])
                }
                break
            case "heatingSetpoint":
                BigDecimal hsp = parseBigDecimalOrNull(rawVal)
                if (hsp != null && cmdMap.containsKey("setHeatingSetpoint")) {
                    ops.add([kind: "command", command: "setHeatingSetpoint", args: [hsp], display: "setHeatingSetpoint(${hsp})"])
                }
                break
            case "coolingSetpoint":
                BigDecimal csp = parseBigDecimalOrNull(rawVal)
                if (csp != null && cmdMap.containsKey("setCoolingSetpoint")) {
                    ops.add([kind: "command", command: "setCoolingSetpoint", args: [csp], display: "setCoolingSetpoint(${csp})"])
                }
                break
            case "thermostatSetpoint":
                BigDecimal tsp = parseBigDecimalOrNull(rawVal)
                if (tsp != null && cmdMap.containsKey("setThermostatSetpoint")) {
                    ops.add([kind: "command", command: "setThermostatSetpoint", args: [tsp], display: "setThermostatSetpoint(${tsp})"])
                }
                break
            case "thermostatMode":
                String tm = rawVal.toString().trim()
                if (tm && cmdMap.containsKey("setThermostatMode")) {
                    ops.add([kind: "command", command: "setThermostatMode", args: [tm], display: "setThermostatMode('${tm}')"])
                }
                break
            case "thermostatFanMode":
                String tfm = rawVal.toString().trim()
                if (tfm && cmdMap.containsKey("setThermostatFanMode")) {
                    ops.add([kind: "command", command: "setThermostatFanMode", args: [tfm], display: "setThermostatFanMode('${tfm}')"])
                }
                break
            case "position":
                Integer pos = parseIntClamped(rawVal, 0, 100)
                if (pos != null && cmdMap.containsKey("setPosition")) {
                    ops.add([kind: "command", command: "setPosition", args: [pos], display: "setPosition(${pos})"])
                }
                break
            case "windowShade":
            case "valve":
                String ov = rawVal.toString().trim().toLowerCase()
                if ((ov == "open" || ov == "opening") && cmdMap.containsKey("open")) {
                    ops.add([kind: "command", command: "open", args: [], display: "open()"])
                } else if ((ov == "closed" || ov == "closing" || ov == "close") && cmdMap.containsKey("close")) {
                    ops.add([kind: "command", command: "close", args: [], display: "close()"])
                }
                break
            case "lock":
                String lv = rawVal.toString().trim().toLowerCase()
                if ((lv == "locked" || lv == "lock") && cmdMap.containsKey("lock")) {
                    ops.add([kind: "command", command: "lock", args: [], display: "lock()"])
                } else if ((lv == "unlocked" || lv == "unlock") && cmdMap.containsKey("unlock")) {
                    ops.add([kind: "command", command: "unlock", args: [], display: "unlock()"])
                }
                break
            case "speed":
                String spd = rawVal.toString().trim()
                if (spd && cmdMap.containsKey("setSpeed")) {
                    ops.add([kind: "command", command: "setSpeed", args: [spd], display: "setSpeed('${spd}')"])
                }
                break
            case "volume":
                Integer vol = parseIntClamped(rawVal, 0, 100)
                if (vol != null && cmdMap.containsKey("setVolume")) {
                    ops.add([kind: "command", command: "setVolume", args: [vol], display: "setVolume(${vol})"])
                }
                break
            case "mute":
                String mv = rawVal.toString().trim().toLowerCase()
                if (mv == "muted" && cmdMap.containsKey("mute")) {
                    ops.add([kind: "command", command: "mute", args: [], display: "mute()"])
                } else if (mv == "unmuted" && cmdMap.containsKey("unmute")) {
                    ops.add([kind: "command", command: "unmute", args: [], display: "unmute()"])
                }
                break
            case "presence":
                String pv = rawVal.toString().trim().toLowerCase()
                if (pv == "present" && cmdMap.containsKey("arrived")) {
                    ops.add([kind: "command", command: "arrived", args: [], display: "arrived()"])
                } else if ((pv == "not present" || pv == "departed") && cmdMap.containsKey("departed")) {
                    ops.add([kind: "command", command: "departed", args: [], display: "departed()"])
                }
                break
            case "alarm":
                String al = rawVal.toString().trim().toLowerCase()
                if (al in ["off", "siren", "strobe", "both"] && cmdMap.containsKey(al)) {
                    ops.add([kind: "command", command: al, args: [], display: "${al}()"])
                }
                break
            default:
                String drvId = ""
                String drvNm = ""
                String devIdPart = dev.id?.toString()?.trim() ?: ""
                try { drvId = (dev.getDriverId() ?: "").toString() } catch (Exception ignored) {}
                try { drvNm = (dev.getTypeName() ?: "").toString().trim() } catch (Exception ignored) {}
                String dKeyPart = "${drvId}:${drvNm}"
                Map disc = getDiscoveredSchemaForDevice(devIdPart, computeDeviceVariantKey(dev, dKeyPart), dKeyPart)
                if (!(disc?.customSetters instanceof Map) || ((Map) disc.customSetters).isEmpty()) {
                    disc = getDiscoveredSchemaForDriver(dKeyPart)
                }
                Map<String, String> cSetters = (disc?.customSetters instanceof Map) ? (Map<String, String>) disc.customSetters : null
                Map writeSpec = resolveAttributeWriteSpec(ak, "", [], cmdMap, cSetters)
                if (writeSpec.writable == true && writeSpec.setterCommand) {
                    String setter = writeSpec.setterCommand.toString()
                    def typedArg = coerceArgForControl((writeSpec.control ?: "text").toString(), rawVal)
                    ops.add([kind: "command", command: setter, args: [typedArg], display: "${setter}(${typedArg})"])
                }
                break
        }
    }

    // Apply switch on/off last if still unhandled (ensures explicit off turns device off even if CT/color commands turned it on)
    if (stagedAttrs.containsKey("switch") && !handledAttrs.contains("switch")) {
        if (wantsExplicitOn && cmdMap.containsKey("on")) {
            ops.add([kind: "command", command: "on", args: [], display: "on()"])
        } else if (wantsExplicitOff && cmdMap.containsKey("off")) {
            ops.add([kind: "command", command: "off", args: [], display: "off()"])
        }
    }

    if (anyPrefPlanned && runConfigureAfterPrefs && cmdMap.containsKey("configure")) {
        ops.add([kind: "command", command: "configure", args: [], display: "configure()"])
    }

    return ops
}

private Object coerceArgForControl(String control, def rawVal) {
    if (rawVal == null) return null
    if (control == "number") {
        Integer iv = parseIntClamped(rawVal)
        return (iv != null) ? iv : rawVal.toString()
    }
    if (control == "decimal") {
        BigDecimal bd = parseBigDecimalOrNull(rawVal)
        return (bd != null) ? bd : rawVal.toString()
    }
    return rawVal.toString()
}

private void applyDevicePreferenceSetting(def dev, String prefKey, String prefType, def rawVal) {
    String t = (prefType ?: "text").toString().toLowerCase()
    if (t == "bool" || t == "boolean") {
        Boolean bv = (rawVal instanceof Boolean) ? (Boolean) rawVal : (rawVal.toString().trim().toLowerCase() in ["true", "1", "on", "yes"])
        dev.updateSetting(prefKey, [type: "bool", value: bv])
    } else if (t == "number" || t == "integer" || t == "long") {
        BigDecimal bd = parseBigDecimalOrNull(rawVal)
        if (bd != null) {
            dev.updateSetting(prefKey, [type: "number", value: bd.longValue()])
        } else {
            dev.updateSetting(prefKey, [type: "number", value: rawVal.toString()])
        }
    } else if (t == "decimal" || t == "double" || t == "float") {
        BigDecimal bd = parseBigDecimalOrNull(rawVal)
        if (bd != null) {
            dev.updateSetting(prefKey, [type: "decimal", value: bd.doubleValue()])
        } else {
            dev.updateSetting(prefKey, [type: "decimal", value: rawVal.toString()])
        }
    } else if (t == "enum") {
        if (rawVal instanceof List) {
            dev.updateSetting(prefKey, [type: "enum", value: (List) rawVal, multiple: true])
        } else {
            dev.updateSetting(prefKey, [type: "enum", value: rawVal.toString()])
        }
    } else {
        dev.updateSetting(prefKey, [type: "text", value: rawVal.toString()])
    }
}

private Map captureDeviceSnapshotForUndo(def dev, Map changeSpec) {
    Map snap = [
        displayName: (dev.displayName ?: dev.label ?: dev.name ?: "").toString(),
        attributes : [:],
        preferences: [:]
    ]
    Map stagedAttrs = (changeSpec?.attributes instanceof Map) ? (Map) changeSpec.attributes : [:]
    if (!stagedAttrs.isEmpty()) {
        Set<String> keysToCapture = new LinkedHashSet<String>(stagedAttrs.keySet().collect { it.toString() })
        if (keysToCapture.contains("colorTemperature") || keysToCapture.contains("hue") || keysToCapture.contains("saturation")) {
            keysToCapture.add("colorMode")
            keysToCapture.add("colorTemperature")
            keysToCapture.add("hue")
            keysToCapture.add("saturation")
            keysToCapture.add("level")
        }
        for (String ak : keysToCapture) {
            try {
                def cv = dev.currentValue(ak, true)
                if (cv != null) ((Map) snap.attributes).put(ak, normalizeSerializableValue(cv))
            } catch (Exception e) {
                String dName = (dev.displayName ?: dev.label ?: dev.name ?: "Device").toString().trim()
                debugLog("Undo snapshot skipped attribute '${ak}' on device '${dName}' (#${dev.id}): ${e.message}")
            }
        }
    }
    Map stagedPrefs = (changeSpec?.preferences instanceof Map) ? (Map) changeSpec.preferences : [:]
    for (Object pkObj : stagedPrefs.keySet()) {
        String pk = pkObj.toString()
        if (!pk || !SAFE_PREF_KEY_PATTERN.matcher(pk).matches() || SENSITIVE_ATTR_OR_PREF_PATTERN.matcher(pk).matches()) continue
        try {
            def pv = dev.getSetting(pk)
            ((Map) snap.preferences).put(pk, normalizeSerializableValue(pv))
        } catch (Exception e) {
            String dName = (dev.displayName ?: dev.label ?: dev.name ?: "Device").toString().trim()
            debugLog("Undo snapshot skipped preference '${pk}' on device '${dName}' (#${dev.id}): ${e.message}")
        }
    }
    String reqRoom = (changeSpec?.room ?: "").toString().trim()
    if (reqRoom) {
        String curRm = ""
        try { curRm = (dev.roomName ?: "").toString().trim() } catch (Exception ignored) {}
        snap.room = curRm ?: "Unassigned"
    }
    String reqDefState = (changeSpec?.defaultCurrentState ?: "").toString().trim()
    if (reqDefState && (reqDefState == "__CLEAR__" || (SAFE_PREF_KEY_PATTERN.matcher(reqDefState).matches() && !SENSITIVE_ATTR_OR_PREF_PATTERN.matcher(reqDefState).matches()))) {
        String prevDef = ""
        try {
            if (dev.hasProperty("defaultCurrentState")) {
                prevDef = (dev.defaultCurrentState ?: "").toString().trim()
            }
        } catch (Exception ignored) {}
        if (!prevDef) {
            String suppliedPrev = (changeSpec?.prevDefaultCurrentState ?: "").toString().trim()
            if (suppliedPrev && SAFE_PREF_KEY_PATTERN.matcher(suppliedPrev).matches() && !SENSITIVE_ATTR_OR_PREF_PATTERN.matcher(suppliedPrev).matches()) {
                prevDef = suppliedPrev
            }
        }
        snap.defaultCurrentState = prevDef ?: "__CLEAR__"
    }
    return snap
}

private void trimUndoHistoryToBudget(List hist) {
    while (hist.size() > MAX_UNDO_SNAPSHOTS) {
        hist.remove(hist.size() - 1)
    }
    if (hist.size() <= 1) return
    int totalChars = groovy.json.JsonOutput.toJson(hist).length()
    while (hist.size() > 1 && totalChars > MAX_UNDO_HISTORY_STATE_BYTES) {
        def removed = hist.remove(hist.size() - 1)
        totalChars -= (groovy.json.JsonOutput.toJson(removed).length() + 1)
    }
}

private synchronized String pushUndoSnapshotRecord(String summary, Map<String, Map> perDeviceSnapshots, String batchId = "") {
    if (perDeviceSnapshots == null || perDeviceSnapshots.isEmpty()) return ""
    if (!(state.undoHistory instanceof List)) state.undoHistory = []
    List hist = (List) state.undoHistory
    String rawBatchId = (batchId ?: "").toString().trim()
    String cleanBatchId = (rawBatchId && SAFE_ID_TOKEN_PATTERN.matcher(rawBatchId).matches()) ? rawBatchId : ""
    String safeSummary = cleanSchemaText(summary ?: "", 200)
    if (cleanBatchId) {
        for (int i = 0; i < hist.size(); i++) {
            def item = hist[i]
            if (item instanceof Map && ((Map) item).batchId?.toString() == cleanBatchId) {
                Map existing = (Map) item
                Map existingDevs = (existing.devices instanceof Map) ? (Map) existing.devices : new LinkedHashMap()
                for (Map.Entry<String, Map> e : perDeviceSnapshots.entrySet()) {
                    if (!existingDevs.containsKey(e.getKey()) && existingDevs.size() < 250) {
                        existingDevs.put(e.getKey(), e.getValue())
                    }
                }
                existing.devices = existingDevs
                existing.summary = safeSummary ?: "Updated ${existingDevs.size()} device(s)"
                trimUndoHistoryToBudget(hist)
                state.undoHistory = hist
                return (existing.id ?: "").toString()
            }
        }
    }
    String snapId = "u_" + now() + "_" + Math.abs(UUID.randomUUID().hashCode() % 10000)
    Map rec = [
        id       : snapId,
        createdAt: now(),
        summary  : safeSummary ?: "Bulk update",
        devices  : perDeviceSnapshots
    ]
    if (cleanBatchId) rec.batchId = cleanBatchId
    hist.add(0, rec)
    trimUndoHistoryToBudget(hist)
    state.undoHistory = hist
    return snapId
}

private synchronized void updateUndoBatchSummary(String batchId, String summary) {
    String rawBatchId = (batchId ?: "").toString().trim()
    String cleanBatchId = (rawBatchId && SAFE_ID_TOKEN_PATTERN.matcher(rawBatchId).matches()) ? rawBatchId : ""
    String safeSummary = cleanSchemaText(summary ?: "", 200)
    if (!cleanBatchId || !safeSummary || !(state.undoHistory instanceof List)) return
    List hist = (List) state.undoHistory
    for (int i = 0; i < hist.size(); i++) {
        def item = hist[i]
        if (item instanceof Map && ((Map) item).batchId?.toString() == cleanBatchId) {
            ((Map) item).summary = safeSummary
            trimUndoHistoryToBudget(hist)
            state.undoHistory = hist
            return
        }
    }
}

Map executeBulkChangesPayload(Map body) {
    if (body?.finalizeBatch == true) {
        if (body?.stepFailures instanceof List) {
            List rawFails = (List) body.stepFailures
            int maxLog = Math.min(rawFails.size(), 50)
            for (int fi = 0; fi < maxLog; fi++) {
                def fObj = rawFails[fi]
                if (!(fObj instanceof Map)) continue
                Map fm = (Map) fObj
                String fId = cleanSchemaText((fm.deviceId ?: "").toString().trim(), 32)
                String fName = cleanSchemaText((fm.displayName ?: "Device ${fId}").toString().trim(), 100)
                String fErr = sanitizeLogMessage(cleanSchemaText((fm.error ?: "Update failed").toString().trim(), 180))
                if (fId) {
                    warnLog("Device '${fName}' (#${fId}) update failed: ${fErr}")
                }
            }
        }
        String finalSummary = cleanSchemaText((body?.summary ?: "").toString().trim(), 200)
        String undoBatchId = (body?.undoBatchId ?: "").toString().trim()
        if (undoBatchId && finalSummary) {
            updateUndoBatchSummary(undoBatchId, finalSummary)
        }
        if (finalSummary && body?.silentBatchStep != true) {
            infoLog(finalSummary)
        }
        return [
            ok         : true,
            finalized  : true,
            undoHistory: getUndoHistorySummaryList()
        ]
    }
    Boolean dryRun = (body?.dryRun == true)
    List rawChanges = (body?.changes instanceof List) ? (List) body.changes : []
    if (rawChanges.isEmpty()) {
        return [ok: false, error: "No staged device changes provided."]
    }
    if (rawChanges.size() > 250) {
        rawChanges = rawChanges.subList(0, 250)
    }

    int pacingMs = getDefaultPacingMs()
    Boolean runConfigure = (body?.runConfigureAfterPrefs != null)
        ? (body.runConfigureAfterPrefs == true)
        : (settings?.autoConfigurePrefs == true)

    Map<String, Object> authorizedMap = (rawChanges.size() > 1) ? getAuthorizedDevicesById() : null
    Map<String, Map<String, Map>> localCmdCache = new LinkedHashMap<String, Map<String, Map>>()
    List<Map> results = []
    Map<String, Map> undoDevices = new LinkedHashMap<String, Map>()
    int totalOpsExecuted = 0
    int devicesTouched = 0
    int failedDevicesCount = 0

    for (int idx = 0; idx < rawChanges.size(); idx++) {
        def item = rawChanges[idx]
        if (!(item instanceof Map)) continue
        Map changeSpec = (Map) item
        String devId = (changeSpec.deviceId ?: "").toString().trim()
        def dev = (authorizedMap != null) ? authorizedMap.get(devId) : findAuthorizedDeviceById(devId)
        if (dev == null) {
            results.add([deviceId: devId, ok: false, error: "Device not authorized or not found."])
            continue
        }

        Map<String, Map> cmdMap = getCachedOrBuildDeviceCommandsCatalog(dev, localCmdCache)
        List<Map> ops = planDeviceOperations(dev, changeSpec, cmdMap, runConfigure)
        String devName = (dev.displayName ?: dev.label ?: dev.name ?: "Device ${devId}").toString()

        if (ops.isEmpty()) {
            results.add([deviceId: devId, displayName: devName, ok: true, skipped: true, operations: []])
            continue
        }

        if (dryRun) {
            results.add([
                deviceId   : devId,
                displayName: devName,
                ok         : true,
                dryRun     : true,
                operations : ops.collect { [kind: it.kind, display: it.display] }
            ])
            totalOpsExecuted += ops.size()
            devicesTouched++
            continue
        }

        if (body?.skipUndo != true) {
            undoDevices.put(devId, captureDeviceSnapshotForUndo(dev, changeSpec))
        }

        List<String> executedDisplays = []
        List<String> errors = []
        boolean hadPrefOp = false
        for (Map op : ops) {
            try {
                if (op.kind == "room" || op.kind == "defaultCurrentState") {
                    // Authoritative roomId (/device/update) & defaultCurrentState (/device/setDefaultCurrentState) run with read-back verification in browser runner; backend records op & Undo snapshot
                } else if (op.kind == "preference") {
                    applyDevicePreferenceSetting(dev, op.key.toString(), op.type.toString(), op.value)
                    hadPrefOp = true
                } else if (op.kind == "command") {
                    String cmdName = op.command.toString()
                    List args = (op.args instanceof List) ? (List) op.args : []
                    if (args.isEmpty()) {
                        dev."${cmdName}"()
                    } else {
                        dev."${cmdName}"(*args)
                    }
                }
                executedDisplays.add(op.display.toString())
                totalOpsExecuted++
            } catch (Exception ex) {
                String cleanErr = sanitizeLogMessage(ex.message)
                warnLog("Device '${devName}' (#${devId}) failed '${op.display}': ${cleanErr}")
                errors.add("${op.display}: ${cleanErr}")
            }
        }
        if (hadPrefOp && errors.isEmpty()) {
            try {
                if (dev.hasCommand("updated")) dev.updated()
            } catch (Exception e) {
                warnLog("Device '${devName}' (#${devId}) updated() failed: ${sanitizeLogMessage(e.message)}")
            }
        }

        devicesTouched++
        if (!errors.isEmpty()) failedDevicesCount++
        results.add([
            deviceId   : devId,
            displayName: devName,
            ok         : errors.isEmpty(),
            operations : executedDisplays,
            errors     : errors
        ])
    }

    String undoId = ""
    if (!dryRun && (!undoDevices.isEmpty() || devicesTouched > 0)) {
        String customSummary = (body?.summary ?: "").toString().trim()
        String undoBatchId = (body?.undoBatchId ?: "").toString().trim()
        String summaryText = customSummary ?: "Updated ${devicesTouched} device(s) (${totalOpsExecuted} operation(s))"
        if (!undoDevices.isEmpty()) {
            undoId = pushUndoSnapshotRecord(summaryText, undoDevices, undoBatchId)
        }
        if (body?.silentBatchStep != true) {
            String logSummary = (failedDevicesCount > 0) ? "${summaryText} (${failedDevicesCount} device step error(s))" : summaryText
            infoLog(logSummary)
        }
    }

    return [
        ok              : true,
        dryRun          : dryRun,
        devicesTouched  : devicesTouched,
        totalOperations : totalOpsExecuted,
        pacingMs        : pacingMs,
        undoSnapshotId  : undoId,
        undoHistory     : getUndoHistorySummaryList(),
        results         : results
    ]
}

Map executeBulkCustomCommandPayload(Map body) {
    String cmdName = (body?.command ?: "").toString().trim()
    if (!cmdName || !SAFE_PREF_KEY_PATTERN.matcher(cmdName).matches()) {
        return [ok: false, error: "Valid command name is required."]
    }
    List rawIds = (body?.deviceIds instanceof List) ? (List) body.deviceIds : []
    if (rawIds.isEmpty()) {
        return [ok: false, error: "Select at least one device."]
    }
    if (rawIds.size() > 250) {
        rawIds = rawIds.subList(0, 250)
    }
    List rawArgs = (body?.args instanceof List) ? (List) body.args : []
    if (rawArgs.size() > 16) {
        rawArgs = rawArgs.subList(0, 16)
    }
    Map<String, Object> authorizedMap = (rawIds.size() > 1) ? getAuthorizedDevicesById() : null
    Map<String, Map<String, Map>> localCmdCache = new LinkedHashMap<String, Map<String, Map>>()
    List<Map> results = []
    int okCount = 0

    for (int i = 0; i < rawIds.size(); i++) {
        String devId = rawIds[i]?.toString()?.trim()
        def dev = (authorizedMap != null) ? authorizedMap.get(devId) : findAuthorizedDeviceById(devId)
        if (dev == null) {
            results.add([deviceId: devId, ok: false, error: "Device not authorized."])
            continue
        }
        String devName = (dev.displayName ?: dev.label ?: dev.name ?: "Device ${devId}").toString()
        Map<String, Map> cmdMap = getCachedOrBuildDeviceCommandsCatalog(dev, localCmdCache)
        if (!cmdMap.containsKey(cmdName)) {
            results.add([deviceId: devId, displayName: devName, ok: false, skipped: true, error: "Command '${cmdName}' not supported on this driver."])
            continue
        }

        Map cmdSpec = cmdMap.get(cmdName)
        List<Map> paramDefs = (List<Map>) (cmdSpec.parameters ?: [])
        List coercedArgs = []
        for (int aIdx = 0; aIdx < rawArgs.size(); aIdx++) {
            def rv = rawArgs[aIdx]
            if (rv == null || rv.toString() == "") continue
            String pType = (aIdx < paramDefs.size() ? (paramDefs[aIdx].type ?: "STRING") : "STRING").toString().toUpperCase()
            if (pType in ["NUMBER", "INTEGER", "LONG"]) {
                Integer iv = parseIntClamped(rv)
                coercedArgs.add(iv != null ? iv : rv.toString())
            } else if (pType in ["DECIMAL", "DOUBLE", "FLOAT", "BIGDECIMAL"]) {
                BigDecimal bd = parseBigDecimalOrNull(rv)
                coercedArgs.add(bd != null ? bd : rv.toString())
            } else {
                coercedArgs.add(rv.toString())
            }
        }

        try {
            if (coercedArgs.isEmpty()) {
                dev."${cmdName}"()
            } else {
                dev."${cmdName}"(*coercedArgs)
            }
            okCount++
            results.add([deviceId: devId, displayName: devName, ok: true, command: cmdName])
        } catch (Exception ex) {
            String cleanErr = sanitizeLogMessage(ex.message)
            warnLog("Device '${devName}' (#${devId}) failed custom command '${cmdName}': ${cleanErr}")
            results.add([deviceId: devId, displayName: devName, ok: false, error: cleanErr])
        }
    }

    if (body?.silentBatchStep != true) {
        infoLog("Executed custom command '${cmdName}' on ${okCount}/${rawIds.size()} device(s).")
    }
    return [ok: true, command: cmdName, succeeded: okCount, total: rawIds.size(), results: results]
}

Map rollbackUndoSnapshotPayload(String snapshotId, Boolean planOnly = false) {
    List hist = (state?.undoHistory instanceof List) ? (List) state.undoHistory : []
    if (hist.isEmpty()) return [ok: false, error: "No undo snapshots available."]

    Map targetSnap = null
    if (snapshotId) {
        targetSnap = (Map) hist.find { (it instanceof Map) && ((Map) it).id?.toString() == snapshotId }
    } else {
        targetSnap = (Map) hist[0]
    }
    if (targetSnap == null) return [ok: false, error: "Requested undo snapshot was not found."]

    Map devSnaps = (targetSnap.devices instanceof Map) ? (Map) targetSnap.devices : [:]
    List<Map> restoreChanges = []
    for (Map.Entry entry : devSnaps.entrySet()) {
        String devId = entry.key.toString()
        if (!(entry.value instanceof Map)) continue
        Map snap = (Map) entry.value
        Map origAttrs = (snap.attributes instanceof Map) ? new LinkedHashMap((Map) snap.attributes) : [:]
        // Color-mode aware restore so CT bulbs don't restore stale RGB or vice versa
        String cMode = (origAttrs.remove("colorMode") ?: "").toString().toUpperCase()
        if (cMode == "CT") {
            origAttrs.remove("hue")
            origAttrs.remove("saturation")
        } else if (cMode == "RGB") {
            origAttrs.remove("colorTemperature")
        }

        Map ch = [
            deviceId   : devId,
            attributes : origAttrs,
            preferences: (snap.preferences instanceof Map) ? new LinkedHashMap((Map) snap.preferences) : [:]
        ]
        if (snap.room != null && snap.room.toString().trim() != "") {
            ch.room = snap.room.toString().trim()
        }
        if (snap.defaultCurrentState != null && snap.defaultCurrentState.toString().trim() != "") {
            ch.defaultCurrentState = snap.defaultCurrentState.toString().trim()
        }
        restoreChanges.add(ch)
    }

    if (planOnly) {
        return [
            ok            : true,
            planOnly      : true,
            restoredId    : targetSnap.id,
            summary       : targetSnap.summary,
            restoreChanges: restoreChanges,
            undoHistory   : getUndoHistorySummaryList()
        ]
    }

    Map execRes = executeBulkChangesPayload([
        changes : restoreChanges,
        skipUndo: true,
        summary : "Restored Undo Snapshot"
    ])
    infoLog("Rolled back Undo Snapshot '${targetSnap.summary ?: targetSnap.id}' across ${restoreChanges.size()} device(s).")
    return [
        ok         : true,
        restoredId : targetSnap.id,
        summary    : targetSnap.summary,
        execution  : execRes,
        undoHistory: getUndoHistorySummaryList()
    ]
}
