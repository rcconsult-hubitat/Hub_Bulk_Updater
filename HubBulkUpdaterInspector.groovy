library(
    name: "HubBulkUpdaterInspector",
    namespace: "rcHubBulkUpdater",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Device, Power Source, Attribute, Capability Command, and Driver Preference Introspection Library for Hub Bulk Updater."
)

// ============================================================================
// DEVICE, ATTRIBUTE, COMMAND & DRIVER PREFERENCE INTROSPECTION
// ============================================================================

Boolean hasAnyAuthorizedDevice() {
    if (!settings) return false
    for (Map cat : DEVICE_POOL_CATALOG) {
        String ik = (cat.input ?: "").toString().trim()
        if (!ik) continue
        def raw = settings[ik]
        if (!raw) continue
        if (raw instanceof Collection) {
            for (def dev : (Collection) raw) {
                if (dev?.id != null) return true
            }
        } else if (raw?.id != null) {
            return true
        }
    }
    return false
}

Boolean isDevicePoolConfigured() {
    return hasAnyAuthorizedDevice()
}

def findAuthorizedDeviceById(String targetId) {
    String tid = (targetId ?: "").toString().trim()
    if (!tid || !settings) return null
    for (Map cat : DEVICE_POOL_CATALOG) {
        String ik = (cat.input ?: "").toString().trim()
        if (!ik) continue
        def raw = settings[ik]
        if (!raw) continue
        if (raw instanceof Collection) {
            for (def dev : (Collection) raw) {
                if (dev != null && dev.id?.toString()?.trim() == tid) return dev
            }
        } else if (raw.id?.toString()?.trim() == tid) {
            return raw
        }
    }
    return null
}

List<Object> getAuthorizedDeviceList() {
    Map<String, Object> dedup = new LinkedHashMap<String, Object>()
    List<String> inputKeys = []
    for (Map cat : DEVICE_POOL_CATALOG) {
        String ik = (cat.input ?: "").toString().trim()
        if (ik && !inputKeys.contains(ik)) inputKeys.add(ik)
    }
    for (String key : inputKeys) {
        def raw = settings ? settings[key] : null
        if (!raw) continue
        List<Object> list = (raw instanceof Collection) ? new ArrayList<Object>((Collection) raw) : [raw]
        for (def dev : list) {
            if (dev == null) continue
            String idStr = dev.id?.toString()?.trim()
            if (idStr) dedup.put(idStr, dev)
        }
    }
    List<Object> sorted = new ArrayList<Object>(dedup.values())
    sorted.sort { a, b ->
        String na = nordicSortKey(a?.displayName ?: a?.label ?: a?.name ?: "")
        String nb = nordicSortKey(b?.displayName ?: b?.label ?: b?.name ?: "")
        int cmp = na <=> nb
        if (cmp != 0) return cmp
        return (a?.id?.toString() ?: "").compareTo(b?.id?.toString() ?: "")
    }
    return sorted
}

Map<String, Object> getAuthorizedDevicesById() {
    Map<String, Object> out = new LinkedHashMap<String, Object>()
    for (def dev : getAuthorizedDeviceList()) {
        String idStr = dev?.id?.toString()?.trim()
        if (idStr) out.put(idStr, dev)
    }
    return out
}

String detectDeviceProtocol(def dev) {
    if (dev == null) return "Virtual / LAN"
    try {
        if (dev.isControllerZigbee()) return "Zigbee"
    } catch (Exception ignored) {}
    try {
        if (dev.isControllerZWave()) return "Z-Wave"
    } catch (Exception ignored) {}
    try {
        if (dev.isControllerMatter()) return "Matter"
    } catch (Exception ignored) {}
    try {
        if (dev.isLinkedDevice()) return "Hub Mesh / Linked"
    } catch (Exception ignored) {}
    try {
        String ctrl = (dev.getControllerType() ?: "").toString().trim().toUpperCase()
        if (ctrl == "ZGB" || ctrl.contains("ZIGBEE")) return "Zigbee"
        if (ctrl == "ZWV" || ctrl.contains("ZWAVE") || ctrl.contains("Z-WAVE")) return "Z-Wave"
        if (ctrl == "MAT" || ctrl.contains("MATTER")) return "Matter"
    } catch (Exception ignored) {}
    String tName = (dev.getTypeName() ?: "").toString().toLowerCase()
    if (tName.contains("virtual")) return "Virtual"
    return "Virtual / LAN"
}

Map detectDevicePowerInfo(def dev, List<String> capabilities, Map<String, Map> stateRecMap) {
    Integer batteryPct = null
    def rawBat = stateRecMap?.get("battery")?.value
    if (rawBat != null) {
        try {
            BigDecimal bd = new BigDecimal(NON_NUMERIC_STRIP_PATTERN.matcher(rawBat.toString()).replaceAll("").trim())
            batteryPct = Math.max(0, Math.min(100, bd.setScale(0, BigDecimal.ROUND_HALF_UP).intValue()))
        } catch (Exception ignored) {}
    }

    String explicitPs = (stateRecMap?.get("powerSource")?.value ?: "").toString().trim().toLowerCase()
    if (!explicitPs && dev != null) {
        try { explicitPs = (dev.getDataValue("powerSource") ?: "").toString().trim().toLowerCase() } catch (Exception ignored) {}
    }
    if (explicitPs == "battery") {
        return [powerSource: "battery", batteryPct: batteryPct]
    }
    if (explicitPs == "mains" || explicitPs == "dc") {
        return [powerSource: "mains", batteryPct: batteryPct]
    }

    Boolean hasBatteryCap = (capabilities != null && capabilities.any { String c -> c != null && c.equalsIgnoreCase("Battery") })
    if (hasBatteryCap || batteryPct != null) {
        return [powerSource: "battery", batteryPct: batteryPct]
    }
    return [powerSource: "mains", batteryPct: null]
}

String computeDeviceVariantKey(def dev, String driverKey) {
    if (!driverKey) return ""
    List<String> parts = []
    try {
        Map dMap = dev?.getData()
        if (dMap instanceof Map && !dMap.isEmpty()) {
            for (String dk : ["manufacturer", "model", "deviceType", "deviceId", "firmwareMT", "application", "softwareBuild", "firmwareVersion", "inClusters", "endpointId"]) {
                def rawV = dMap.get(dk)
                if (rawV != null) {
                    String sv = rawV.toString().trim()
                    if (sv) parts.add("${dk}=${sv}")
                }
            }
        }
    } catch (Exception ignored) {}
    String sig = parts.isEmpty() ? "std" : Integer.toUnsignedString(parts.join("|").hashCode(), 16)
    return "${driverKey}::${sig}"
}

Set<String> collectActiveDriverKeys() {
    Set<String> keys = new HashSet<String>()
    for (def dev : getAuthorizedDeviceList()) {
        if (dev == null) continue
        String idStr = dev.id?.toString()?.trim() ?: ""
        String drvIdPart = ""
        String driverName = ""
        try { drvIdPart = (dev.getDriverId() ?: "").toString() } catch (Exception ignored) {}
        try { driverName = (dev.getTypeName() ?: "").toString().trim() } catch (Exception ignored) {}
        if (drvIdPart || driverName) {
            String dKey = "${drvIdPart}:${driverName}".toString()
            keys.add(dKey)
            keys.add(computeDeviceVariantKey(dev, dKey))
        }
        if (idStr) keys.add("dev:${idStr}".toString())
    }
    return keys
}

List<String> getEffectivePreferenceKeyProbeList() {
    List<String> sorted = new ArrayList<String>(COMMON_DRIVER_PREFERENCE_KEYS)
    sorted.sort { a, b -> a.compareToIgnoreCase(b) }
    return sorted
}

Map<String, String> getSyncedDriverVersionsMap() {
    Map<String, String> out = new LinkedHashMap<String, String>()
    if (state?.discoveredDriverSchemas instanceof Map) {
        Map raw = (Map) state.discoveredDriverSchemas
        for (Map.Entry e : raw.entrySet()) {
            if (e.key != null && e.value instanceof Map) {
                out.put(e.key.toString(), (((Map) e.value).version ?: "1").toString())
            }
        }
    }
    return out
}

Map getDiscoveredSchemaForDriver(String driverKey) {
    if (!driverKey || !(state?.discoveredDriverSchemas instanceof Map)) return null
    def entry = ((Map) state.discoveredDriverSchemas).get(driverKey)
    return (entry instanceof Map) ? (Map) entry : null
}

Map getDiscoveredSchemaForDevice(String devId, String variantKey, String driverKey) {
    if (!(state?.discoveredDriverSchemas instanceof Map)) return null
    Map store = (Map) state.discoveredDriverSchemas
    if (devId) {
        def devEntry = store.get("dev:${devId}".toString())
        if (devEntry instanceof Map) return (Map) devEntry
    }
    if (variantKey) {
        def varEntry = store.get(variantKey)
        if (varEntry instanceof Map) return (Map) varEntry
    }
    if (driverKey) {
        def drvEntry = store.get(driverKey)
        if (drvEntry instanceof Map) return (Map) drvEntry
    }
    return null
}

String lookupDiscoveredDriverPrefType(def dev, String prefKey) {
    if (dev == null || !prefKey) return ""
    String idStr = dev.id?.toString()?.trim() ?: ""
    String drvIdPart = ""
    String driverName = ""
    try { drvIdPart = (dev.getDriverId() ?: "").toString() } catch (Exception ignored) {}
    try { driverName = (dev.getTypeName() ?: "").toString().trim() } catch (Exception ignored) {}
    String dKey = "${drvIdPart}:${driverName}"
    String vKey = computeDeviceVariantKey(dev, dKey)
    Map schema = getDiscoveredSchemaForDevice(idStr, vKey, dKey)
    if (schema?.preferences instanceof List) {
        for (def item : (List) schema.preferences) {
            if (item instanceof Map && ((Map) item).key?.toString() == prefKey) {
                return (((Map) item).type ?: "").toString().toLowerCase()
            }
        }
    }
    return ""
}

String normalizeSemanticPreferenceTitle(String rawTitle, String fallbackKey) {
    String base = cleanSchemaText(rawTitle ?: "", 80)
    if (!base) return fallbackKey ?: ""
    String s = PREF_TITLE_LEAD_NUM_PATTERN.matcher(base).replaceFirst("").trim()
    s = PREF_TITLE_TRAIL_NUM_PATTERN.matcher(s).replaceFirst("").trim()
    while (s.endsWith(":") || s.endsWith("-") || s.endsWith("\u2013") || s.endsWith("\u2014")) {
        s = s.substring(0, s.length() - 1).trim()
    }
    return s ?: base
}

String buildPreferenceDomainSignature(String pType, Map dMeta) {
    String tp = (pType ?: "text").toLowerCase()
    if (tp == "bool" || tp == "boolean") return "bool"
    if (tp == "enum" && dMeta?.options instanceof List && !((List) dMeta.options).isEmpty()) {
        List<String> pairs = []
        for (def o : (List) dMeta.options) {
            if (o instanceof Map && ((Map) o).value != null) {
                String ov = ((Map) o).value.toString().trim()
                String ol = (((Map) o).label ?: ov).toString().trim().toLowerCase()
                pairs.add("${ov}=${ol}".toString())
            }
        }
        pairs.sort()
        return "enum_" + Integer.toUnsignedString(pairs.join("|").hashCode(), 16)
    }
    if (tp == "number" || tp == "decimal") {
        String minS = (dMeta?.min != null) ? dMeta.min.toString() : ""
        String maxS = (dMeta?.max != null) ? dMeta.max.toString() : ""
        return "num_${minS}_${maxS}"
    }
    return tp
}

private String cleanSchemaText(def raw, int maxLen = 80) {
    if (raw == null) return ""
    String stripped = HTML_TAG_STRIP_PATTERN.matcher(raw.toString()).replaceAll(" ")
    String s = MULTI_WS_COLLAPSE_PATTERN.matcher(stripped).replaceAll(" ").trim()
    return (s.length() > maxLen) ? s.substring(0, maxLen).trim() : s
}

synchronized Map syncDiscoveredDriverSchemas(Map body) {
    if (!(body?.schemas instanceof Map)) {
        return [ok: false, error: "schemas map is required."]
    }
    Map incoming = (Map) body.schemas
    if (!(state.discoveredDriverSchemas instanceof Map)) {
        state.discoveredDriverSchemas = new LinkedHashMap()
    }
    Map store = (Map) state.discoveredDriverSchemas
    int updatedCount = 0
    int processedIncoming = 0

    for (Map.Entry entry : incoming.entrySet()) {
        if (processedIncoming >= 250) break
        processedIncoming++
        String driverKey = (entry.key ?: "").toString().trim()
        if (!driverKey || driverKey.length() > 160 || !(entry.value instanceof Map)) continue
        Map spec = (Map) entry.value
        String verStr = cleanSchemaText(spec.version ?: "1", 40) ?: "1"

        List<Map> cleanPrefs = []
        Set<String> seenPrefKeys = new HashSet<String>()
        if (spec.preferences instanceof Collection) {
            for (def pObj : (Collection) spec.preferences) {
                if (cleanPrefs.size() >= 200) break
                if (!(pObj instanceof Map)) continue
                Map pm = (Map) pObj
                String pk = (pm.key ?: "").toString().trim()
                if (!pk || !SAFE_PREF_KEY_PATTERN.matcher(pk).matches()) continue
                if (SENSITIVE_ATTR_OR_PREF_PATTERN.matcher(pk).matches() || seenPrefKeys.contains(pk)) continue
                String pType = (pm.type ?: "text").toString().trim().toLowerCase()
                if (pType in ["hidden", "password"]) continue
                if (!(pType in ["bool", "boolean", "enum", "number", "decimal", "text", "string"])) pType = "text"
                if (pType == "boolean") pType = "bool"
                if (pType == "string") pType = "text"

                String pTitle = cleanSchemaText(pm.title ?: pk, 80) ?: pk
                List<Map> cleanOpts = []
                if (pType == "enum" && pm.options instanceof Collection) {
                    Set<String> seenOptVals = new HashSet<String>()
                    for (def oObj : (Collection) pm.options) {
                        if (cleanOpts.size() >= 100) break
                        String ov = ""
                        String ol = ""
                        if (oObj instanceof Map) {
                            ov = (((Map) oObj).value != null) ? ((Map) oObj).value.toString() : ""
                            ol = cleanSchemaText(((Map) oObj).label != null ? ((Map) oObj).label : ov, 80)
                        } else if (oObj != null) {
                            ov = oObj.toString()
                            ol = cleanSchemaText(ov, 80)
                        }
                        if (ov != "" && !seenOptVals.contains(ov)) {
                            seenOptVals.add(ov)
                            cleanOpts.add([value: ov, label: (ol ?: ov)])
                        }
                    }
                    cleanOpts.sort { a, b ->
                        int c = nordicSortKey(a.label) <=> nordicSortKey(b.label)
                        return (c != 0) ? c : (nordicSortKey(a.value) <=> nordicSortKey(b.value))
                    }
                }

                Map pEntry = [key: pk, type: pType, title: pTitle]
                if (!cleanOpts.isEmpty()) pEntry.options = cleanOpts
                if ((pType == "number" || pType == "decimal") && pm.range) {
                    Map rb = parseHubitatRangeBounds(pm.range.toString())
                    if (rb.min != null) pEntry.min = rb.min
                    if (rb.max != null) pEntry.max = rb.max
                }
                cleanPrefs.add(pEntry)
                seenPrefKeys.add(pk)
            }
        }
        cleanPrefs.sort { a, b -> a.key.toString().compareToIgnoreCase(b.key.toString()) }

        Map<String, String> cleanSetters = new LinkedHashMap<String, String>()
        if (spec.customSetters instanceof Map) {
            for (Map.Entry se : ((Map) spec.customSetters).entrySet()) {
                if (cleanSetters.size() >= 100) break
                String ak = (se.key ?: "").toString().trim()
                String ck = (se.value ?: "").toString().trim()
                if (ak && ck && SAFE_PREF_KEY_PATTERN.matcher(ak).matches() && SAFE_PREF_KEY_PATTERN.matcher(ck).matches()) {
                    if (!SENSITIVE_ATTR_OR_PREF_PATTERN.matcher(ak).matches()) {
                        cleanSetters.put(ak, ck)
                    }
                }
            }
        }

        store.put(driverKey, [
            version      : verStr,
            updatedAt    : now(),
            isDynamic    : (spec.isDynamic == true),
            preferences  : cleanPrefs,
            customSetters: cleanSetters
        ])
        updatedCount++
    }

    // Prune schemas for drivers no longer assigned to any authorized device on the hub
    Set<String> activeDriverKeys = collectActiveDriverKeys()
    if (!activeDriverKeys.isEmpty()) {
        store.keySet().removeIf { Object k -> k != null && !activeDriverKeys.contains(k.toString()) && !incoming.containsKey(k) }
    }

    while (store.size() > 220) {
        Object firstKey = store.keySet().iterator().next()
        store.remove(firstKey)
    }
    // Bound serialized state byte size without O(K^2) full-map re-serialization
    int storeChars = groovy.json.JsonOutput.toJson(store).length()
    if (store.size() > 1 && storeChars > MAX_DRIVER_SCHEMA_STATE_BYTES) {
        List<Map.Entry> byAge = new ArrayList<Map.Entry>(store.entrySet())
        byAge.sort { Map.Entry a, Map.Entry b ->
            long ta = (a.value instanceof Map && ((Map) a.value).updatedAt instanceof Number)
                ? ((Number) ((Map) a.value).updatedAt).longValue()
                : 0L
            long tb = (b.value instanceof Map && ((Map) b.value).updatedAt instanceof Number)
                ? ((Number) ((Map) b.value).updatedAt).longValue()
                : 0L
            return (ta <=> tb)
        }
        for (int idx = 0; idx < byAge.size() && store.size() > 1 && storeChars > MAX_DRIVER_SCHEMA_STATE_BYTES; idx++) {
            Map.Entry victim = byAge[idx]
            int delta = groovy.json.JsonOutput.toJson([(victim.key): victim.value]).length()
            store.remove(victim.key)
            storeChars -= Math.max(2, delta - 1)
        }
    }
    state.discoveredDriverSchemas = store
    DRIVER_PREF_SCHEMA_CACHE.clear()
    DRIVER_STATIC_META_CACHE.clear()
    debugLog("Synced ${updatedCount} local driver schema(s) (total cached drivers: ${store.size()}).")
    return [ok: true, updatedCount: updatedCount, totalDrivers: store.size(), syncedDriverVersions: getSyncedDriverVersionsMap()]
}

Map parseHubitatRangeBounds(String rawRange) {
    Map out = [min: null, max: null]
    if (!rawRange) return out
    String r = rawRange.trim()
    int dots = r.indexOf("..")
    if (dots < 0) return out
    String left = r.substring(0, dots).trim()
    String right = r.substring(dots + 2).trim()
    if (left && left != "*") {
        try { out.min = new BigDecimal(left) } catch (Exception ignored) {}
    }
    if (right && right != "*") {
        try { out.max = new BigDecimal(right) } catch (Exception ignored) {}
    }
    return out
}

Map<String, Map> buildDeviceCommandsCatalog(def dev) {
    Map<String, Map> cmdMap = new LinkedHashMap<String, Map>()
    List rawCmds = []
    try {
        rawCmds = dev.getSupportedCommands() ?: []
    } catch (Exception ignored) {}

    for (def c : rawCmds) {
        if (c == null) continue
        String cName = ""
        try { cName = (c.name ?: "").toString().trim() } catch (Exception ignored) {}
        if (!cName) continue

        List<Map> normParams = []
        try {
            List rawParams = c.getParameters()
            if (rawParams) {
                int idx = 0
                for (def p : rawParams) {
                    idx++
                    if (p instanceof Map) {
                        Map pm = (Map) p
                        List<String> constraints = []
                        if (pm.constraints instanceof Collection) {
                            for (def cv : (Collection) pm.constraints) {
                                if (cv != null) constraints.add(cv.toString())
                            }
                        }
                        normParams.add([
                            name       : (pm.name ?: "arg${idx}").toString(),
                            type       : (pm.type ?: "STRING").toString().toUpperCase(),
                            constraints: constraints,
                            required   : (pm.required == true),
                            description: (pm.description ?: "").toString()
                        ])
                    }
                }
            }
        } catch (Exception ignored) {}

        if (normParams.isEmpty()) {
            try {
                List rawArgs = c.getArguments()
                if (rawArgs) {
                    int idx = 0
                    for (def a : rawArgs) {
                        idx++
                        if (a != null) {
                            normParams.add([
                                name       : "arg${idx}",
                                type       : a.toString().toUpperCase(),
                                constraints: [],
                                required   : (idx == 1),
                                description: ""
                            ])
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        String relAttr = ""
        try { relAttr = (c.relatedAttribute ?: "").toString().trim() } catch (Exception ignored) {}

        Map existing = cmdMap.get(cName)
        if (existing == null || normParams.size() > ((List) existing.parameters).size()) {
            cmdMap.put(cName, [
                name            : cName,
                relatedAttribute: relAttr,
                parameters      : normParams
            ])
        }
    }
    return cmdMap
}

Map<String, Map> getCachedOrBuildDeviceCommandsCatalog(def dev, Map<String, Map<String, Map>> localFallbackCache = null) {
    if (dev == null) return [:]
    String idStr = dev.id?.toString()?.trim() ?: ""
    String drvIdPart = ""
    String driverName = ""
    try { drvIdPart = (dev.getDriverId() ?: "").toString() } catch (Exception ignored) {}
    try { driverName = (dev.getTypeName() ?: "").toString().trim() } catch (Exception ignored) {}
    String driverKey = "${drvIdPart}:${driverName}"
    Map discoveredSchema = getDiscoveredSchemaForDevice(idStr, computeDeviceVariantKey(dev, driverKey), driverKey)
    String staticMetaKey = "${driverKey}|${discoveredSchema?.version ?: ''}|${location?.temperatureScale ?: 'C'}"
    Map staticMeta = DRIVER_STATIC_META_CACHE.get(staticMetaKey)
    if (staticMeta?.cmdMap instanceof Map) {
        return (Map<String, Map>) staticMeta.cmdMap
    }
    if (localFallbackCache != null && localFallbackCache.containsKey(staticMetaKey)) {
        return localFallbackCache.get(staticMetaKey)
    }
    Map<String, Map> built = buildDeviceCommandsCatalog(dev)
    if (localFallbackCache != null && (drvIdPart || driverName)) {
        localFallbackCache.put(staticMetaKey, built)
    }
    return built
}

Map resolveAttributeWriteSpec(String attrName, String dataType, List<String> possibleValues, Map<String, Map> cmdMap, Map<String, String> customSetters = null) {
    if (!attrName || cmdMap == null || cmdMap.isEmpty()) return [writable: false]

    switch (attrName) {
        case "switch":
            if (cmdMap.containsKey("on") && cmdMap.containsKey("off")) {
                return [writable: true, control: "enum", options: ["off", "on"], commandHint: "on() / off()"]
            }
            break
        case "level":
            if (cmdMap.containsKey("setLevel")) {
                return [writable: true, control: "number", min: 0, max: 100, step: 1, unit: "%", commandHint: "setLevel(level)"]
            }
            break
        case "colorTemperature":
            if (cmdMap.containsKey("setColorTemperature")) {
                return [writable: true, control: "number", min: 1500, max: 9000, step: 50, unit: "K", commandHint: "setColorTemperature(ct)"]
            }
            break
        case "hue":
            if (cmdMap.containsKey("setHue") || cmdMap.containsKey("setColor")) {
                return [writable: true, control: "number", min: 0, max: 100, step: 1, unit: "%", commandHint: cmdMap.containsKey("setColor") ? "setColor / setHue" : "setHue(hue)"]
            }
            break
        case "saturation":
            if (cmdMap.containsKey("setSaturation") || cmdMap.containsKey("setColor")) {
                return [writable: true, control: "number", min: 0, max: 100, step: 1, unit: "%", commandHint: cmdMap.containsKey("setColor") ? "setColor / setSaturation" : "setSaturation(sat)"]
            }
            break
        case "heatingSetpoint":
            if (cmdMap.containsKey("setHeatingSetpoint")) {
                boolean isF = (location?.temperatureScale == "F")
                String tUnit = "°" + (isF ? "F" : "C")
                return [writable: true, control: "decimal", min: isF ? 40 : 4, max: isF ? 104 : 40, step: 0.5, unit: tUnit, commandHint: "setHeatingSetpoint(temp)"]
            }
            break
        case "coolingSetpoint":
            if (cmdMap.containsKey("setCoolingSetpoint")) {
                boolean isF = (location?.temperatureScale == "F")
                String tUnit = "°" + (isF ? "F" : "C")
                return [writable: true, control: "decimal", min: isF ? 50 : 10, max: isF ? 113 : 45, step: 0.5, unit: tUnit, commandHint: "setCoolingSetpoint(temp)"]
            }
            break
        case "thermostatSetpoint":
            if (cmdMap.containsKey("setThermostatSetpoint")) {
                boolean isF = (location?.temperatureScale == "F")
                String tUnit = "°" + (isF ? "F" : "C")
                return [writable: true, control: "decimal", min: isF ? 40 : 4, max: isF ? 113 : 45, step: 0.5, unit: tUnit, commandHint: "setThermostatSetpoint(temp)"]
            }
            break
        case "thermostatMode":
            if (cmdMap.containsKey("setThermostatMode")) {
                List<String> opts = possibleValues ? new ArrayList<String>(possibleValues) : ["auto", "cool", "emergency heat", "heat", "off"]
                opts.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
                return [writable: true, control: "enum", options: opts, commandHint: "setThermostatMode(mode)"]
            }
            break
        case "thermostatFanMode":
            if (cmdMap.containsKey("setThermostatFanMode")) {
                List<String> opts = possibleValues ? new ArrayList<String>(possibleValues) : ["auto", "circulate", "on"]
                opts.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
                return [writable: true, control: "enum", options: opts, commandHint: "setThermostatFanMode(mode)"]
            }
            break
        case "position":
            if (cmdMap.containsKey("setPosition")) {
                return [writable: true, control: "number", min: 0, max: 100, step: 1, unit: "%", commandHint: "setPosition(pos)"]
            }
            break
        case "windowShade":
            if (cmdMap.containsKey("open") && cmdMap.containsKey("close")) {
                return [writable: true, control: "enum", options: ["closed", "open"], commandHint: "open() / close()"]
            }
            break
        case "lock":
            if (cmdMap.containsKey("lock") && cmdMap.containsKey("unlock")) {
                return [writable: true, control: "enum", options: ["locked", "unlocked"], commandHint: "lock() / unlock()"]
            }
            break
        case "valve":
            if (cmdMap.containsKey("open") && cmdMap.containsKey("close")) {
                return [writable: true, control: "enum", options: ["closed", "open"], commandHint: "open() / close()"]
            }
            break
        case "speed":
            if (cmdMap.containsKey("setSpeed")) {
                List<String> opts = possibleValues ? new ArrayList<String>(possibleValues) : ["auto", "high", "low", "medium", "medium-high", "medium-low", "off", "on"]
                opts.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
                return [writable: true, control: "enum", options: opts, commandHint: "setSpeed(speed)"]
            }
            break
        case "volume":
            if (cmdMap.containsKey("setVolume")) {
                return [writable: true, control: "number", min: 0, max: 100, step: 1, unit: "%", commandHint: "setVolume(vol)"]
            }
            break
        case "mute":
            if (cmdMap.containsKey("mute") && cmdMap.containsKey("unmute")) {
                return [writable: true, control: "enum", options: ["muted", "unmuted"], commandHint: "mute() / unmute()"]
            }
            break
        case "presence":
            if (cmdMap.containsKey("arrived") && cmdMap.containsKey("departed")) {
                return [writable: true, control: "enum", options: ["not present", "present"], commandHint: "arrived() / departed()"]
            }
            break
        case "alarm":
            if (cmdMap.containsKey("off") && (cmdMap.containsKey("both") || cmdMap.containsKey("siren") || cmdMap.containsKey("strobe"))) {
                List<String> opts = []
                if (cmdMap.containsKey("both")) opts.add("both")
                opts.add("off")
                if (cmdMap.containsKey("siren")) opts.add("siren")
                if (cmdMap.containsKey("strobe")) opts.add("strobe")
                return [writable: true, control: "enum", options: opts, commandHint: "alarm command"]
            }
            break
    }

    // Dynamic Setter Discovery: check driver-introspected customSetters first, then set<CapitalizedAttr> or relatedAttribute
    Map matchedCmd = null
    if (customSetters != null && customSetters.containsKey(attrName)) {
        String mappedCmdName = customSetters.get(attrName)
        if (mappedCmdName && cmdMap.containsKey(mappedCmdName)) {
            matchedCmd = cmdMap.get(mappedCmdName)
        }
    }
    if (matchedCmd == null) {
        String capSetter = "set" + attrName.substring(0, 1).toUpperCase() + (attrName.length() > 1 ? attrName.substring(1) : "")
        matchedCmd = cmdMap.get(capSetter)
    }
    if (matchedCmd == null && cmdMap.containsKey(attrName)) {
        Map directCmd = cmdMap.get(attrName)
        List pList = (List) (directCmd?.parameters ?: [])
        if (pList.size() >= 1) matchedCmd = directCmd
    }
    if (matchedCmd == null) {
        for (Map cm : cmdMap.values()) {
            if (attrName.equalsIgnoreCase((cm.relatedAttribute ?: "").toString())) {
                List pList = (List) (cm.parameters ?: [])
                if (pList.size() >= 1) {
                    matchedCmd = cm
                    break
                }
            }
        }
    }

    if (matchedCmd != null) {
        List<Map> paramsList = (List<Map>) (matchedCmd.parameters ?: [])
        if (paramsList.size() >= 1) {
            Map p0 = paramsList[0]
            String pType = (p0.type ?: dataType ?: "STRING").toString().toUpperCase()
            List<String> constraints = (p0.constraints instanceof List) ? new ArrayList<String>((List) p0.constraints) : []
            if (constraints.isEmpty() && possibleValues) {
                constraints.addAll(possibleValues)
            }
            if (!constraints.isEmpty() || pType == "ENUM") {
                constraints.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
                return [writable: true, control: "enum", options: constraints, setterCommand: matchedCmd.name, commandHint: "${matchedCmd.name}(val)"]
            }
            if (pType in ["NUMBER", "INTEGER", "LONG"]) {
                return [writable: true, control: "number", step: 1, setterCommand: matchedCmd.name, commandHint: "${matchedCmd.name}(val)"]
            }
            if (pType in ["DECIMAL", "DOUBLE", "FLOAT", "BIGDECIMAL"]) {
                return [writable: true, control: "decimal", step: 0.1, setterCommand: matchedCmd.name, commandHint: "${matchedCmd.name}(val)"]
            }
            return [writable: true, control: "text", setterCommand: matchedCmd.name, commandHint: "${matchedCmd.name}(val)"]
        }
    }

    return [writable: false]
}

Object normalizeSerializableValue(def rawVal) {
    if (rawVal == null) return null
    if (rawVal instanceof Boolean || rawVal instanceof Number || rawVal instanceof String) return rawVal
    if (rawVal instanceof GString) return rawVal.toString()
    if (rawVal instanceof Date) return ((Date) rawVal).format("yyyy-MM-dd'T'HH:mm:ssZ")
    if (rawVal instanceof Collection) {
        List out = []
        for (def item : (Collection) rawVal) out.add(normalizeSerializableValue(item))
        return out
    }
    return rawVal.toString()
}

Map inspectSingleDevice(def dev, List<String> prefProbeKeys, Boolean skipAttrCache = false) {
    String idStr = dev.id?.toString()?.trim() ?: ""
    String displayName = (dev.displayName ?: dev.label ?: dev.name ?: "Device ${idStr}").toString()
    String labelStr = (dev.getLabel() ?: "").toString()
    String nameStr = (dev.getName() ?: "").toString()
    String roomName = ""
    try { roomName = (dev.getRoomName() ?: "").toString().trim() } catch (Exception ignored) {}
    String driverName = ""
    try { driverName = (dev.getTypeName() ?: "").toString().trim() } catch (Exception ignored) {}
    String drvIdPart = ""
    try { drvIdPart = (dev.getDriverId() ?: "").toString() } catch (Exception ignored) {}
    String driverKey = "${drvIdPart}:${driverName}"
    String variantKey = computeDeviceVariantKey(dev, driverKey)
    Map discoveredSchema = getDiscoveredSchemaForDevice(idStr, variantKey, driverKey)
    Map driverBaseSchema = (discoveredSchema != null && discoveredSchema.customSetters instanceof Map && !((Map) discoveredSchema.customSetters).isEmpty())
        ? discoveredSchema
        : getDiscoveredSchemaForDriver(driverKey)
    Map<String, String> customSetters = (driverBaseSchema?.customSetters instanceof Map) ? (Map<String, String>) driverBaseSchema.customSetters : null
    String defaultCurrentState = ""
    try {
        if (dev.hasProperty("defaultCurrentState")) {
            defaultCurrentState = (dev.defaultCurrentState ?: "").toString().trim()
        }
    } catch (Exception ignored) {}
    String protocol = detectDeviceProtocol(dev)
    String statusStr = ""
    try { statusStr = (dev.getStatus() ?: "").toString().trim() } catch (Exception ignored) {}
    Boolean disabled = false
    try { disabled = (dev.isDisabled() == true) } catch (Exception ignored) {}
    Long lastActEpoch = null
    try {
        Date la = dev.getLastActivity()
        if (la != null) lastActEpoch = la.getTime()
    } catch (Exception ignored) {}

    // Static per-driver metadata cache (capabilities, commands, and writable supported attribute definitions)
    String staticMetaKey = "${driverKey}|${discoveredSchema?.version ?: ''}|${location?.temperatureScale ?: 'C'}"
    Map staticMeta = DRIVER_STATIC_META_CACHE.get(staticMetaKey)
    if (staticMeta == null) {
        Set<String> capSet = new LinkedHashSet<String>()
        try {
            for (def cap : (dev.getCapabilities() ?: [])) {
                String cn = (cap?.name ?: "").toString().trim()
                if (cn) capSet.add(cn)
            }
        } catch (Exception ignored) {}
        List<String> builtCaps = new ArrayList<String>(capSet)
        builtCaps.sort { a, b -> a.compareToIgnoreCase(b) }

        Map<String, Map> builtCmdMap = buildDeviceCommandsCatalog(dev)
        List<String> cmdNames = new ArrayList<String>(builtCmdMap.keySet())
        cmdNames.sort { a, b -> a.compareToIgnoreCase(b) }
        List<Map> builtSortedCmds = []
        for (String cn : cmdNames) {
            builtSortedCmds.add(builtCmdMap.get(cn))
        }

        List<Map> builtAttrSpecs = []
        Set<String> builtStateAttrNames = new LinkedHashSet<String>()
        try {
            for (def attrObj : (dev.getSupportedAttributes() ?: [])) {
                String an = (attrObj?.name ?: "").toString().trim()
                if (!an || an in IGNORED_INTERNAL_ATTRS || SENSITIVE_ATTR_OR_PREF_PATTERN.matcher(an).matches()) continue
                builtStateAttrNames.add(an)
                String dt = ""
                try { dt = (attrObj.getDataType() ?: "").toString().toUpperCase() } catch (Exception ignored) {}
                List<String> pVals = []
                try {
                    List rawVals = attrObj.getPossibleValues() ?: attrObj.getValues()
                    if (rawVals) {
                        for (def rv : rawVals) {
                            if (rv != null) {
                                String sv = rv.toString().trim()
                                if (sv && !pVals.contains(sv)) pVals.add(sv)
                            }
                        }
                    }
                } catch (Exception ignored) {}
                pVals.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
                Map writeSpec = resolveAttributeWriteSpec(an, dt, pVals, builtCmdMap, customSetters)
                if (writeSpec.writable == true) {
                    builtAttrSpecs.add([
                        name          : an,
                        dataType      : dt ?: "STRING",
                        possibleValues: pVals,
                        writeSpec     : writeSpec
                    ])
                }
            }
        } catch (Exception e) {
            debugLog("Failed reading supported attributes for driver '${driverName}': ${e.message}")
        }
        List<String> sortedStateAttrs = new ArrayList<String>(builtStateAttrNames)
        sortedStateAttrs.sort { a, b -> a.compareToIgnoreCase(b) }

        staticMeta = [
            capabilities      : builtCaps,
            cmdMap            : builtCmdMap,
            sortedCommands    : builtSortedCmds,
            supportedAttrSpecs: builtAttrSpecs,
            supportedStateAttrs: sortedStateAttrs
        ]
        if (DRIVER_STATIC_META_CACHE.size() > 256) DRIVER_STATIC_META_CACHE.clear()
        DRIVER_STATIC_META_CACHE.put(staticMetaKey, staticMeta)
    }

    List<String> capabilities = (List<String>) staticMeta.capabilities
    Map<String, Map> cmdMap = (Map<String, Map>) staticMeta.cmdMap
    List<Map> sortedCommands = (List<Map>) staticMeta.sortedCommands

    // Current states map for units + live values
    Map<String, Map> stateRecMap = new LinkedHashMap<String, Map>()
    try {
        for (def st : (dev.getCurrentStates() ?: [])) {
            String an = (st?.name ?: "").toString().trim()
            if (!an) continue
            def val = skipAttrCache ? dev.currentValue(an, true) : st.value
            stateRecMap.put(an, [
                value   : normalizeSerializableValue(val),
                unit    : (st?.unit ?: "").toString(),
                dataType: (st?.dataType ?: "").toString()
            ])
        }
    } catch (Exception e) {
        debugLog("Failed reading currentStates on device '${displayName}' (#${idStr}): ${e.message}")
    }

    // Populate live values onto cached supported writable attributes + any extra present currentStates
    Map<String, Map> attrMeta = new LinkedHashMap<String, Map>()
    for (Map spec : (List<Map>) staticMeta.supportedAttrSpecs) {
        String an = spec.name.toString()
        Map writeSpec = (Map) spec.writeSpec
        List<String> pVals = (List<String>) spec.possibleValues
        Map stRec = stateRecMap.get(an)
        def curVal = (stRec != null) ? stRec.value : (skipAttrCache ? normalizeSerializableValue(dev.currentValue(an, true)) : normalizeSerializableValue(dev.currentValue(an)))
        String unitStr = (stRec?.unit ?: "").toString()
        if (!unitStr && writeSpec.unit) unitStr = writeSpec.unit.toString()

        Map entry = [
            value   : curVal,
            unit    : unitStr,
            dataType: spec.dataType,
            writable: true,
            control : writeSpec.control
        ]
        if (!pVals.isEmpty()) entry.possibleValues = pVals
        if (writeSpec.options) entry.options = writeSpec.options
        if (writeSpec.min != null) entry.min = writeSpec.min
        if (writeSpec.max != null) entry.max = writeSpec.max
        if (writeSpec.step != null) entry.step = writeSpec.step
        if (writeSpec.setterCommand) entry.setterCommand = writeSpec.setterCommand
        if (writeSpec.commandHint) entry.commandHint = writeSpec.commandHint
        attrMeta.put(an, entry)
    }

    for (Map.Entry<String, Map> sr : stateRecMap.entrySet()) {
        String an = sr.key
        if (attrMeta.containsKey(an) || an in IGNORED_INTERNAL_ATTRS || SENSITIVE_ATTR_OR_PREF_PATTERN.matcher(an).matches()) continue
        Map stRec = sr.value
        Map writeSpec = resolveAttributeWriteSpec(an, (stRec.dataType ?: "STRING").toString().toUpperCase(), [], cmdMap, customSetters)
        if (writeSpec.writable != true) continue
        Map entry = [
            value   : stRec.value,
            unit    : (stRec.unit ?: (writeSpec.unit ?: "")).toString(),
            dataType: (stRec.dataType ?: "STRING").toString().toUpperCase(),
            writable: true,
            control : writeSpec.control
        ]
        if (writeSpec.options) entry.options = writeSpec.options
        if (writeSpec.min != null) entry.min = writeSpec.min
        if (writeSpec.max != null) entry.max = writeSpec.max
        if (writeSpec.step != null) entry.step = writeSpec.step
        if (writeSpec.setterCommand) entry.setterCommand = writeSpec.setterCommand
        if (writeSpec.commandHint) entry.commandHint = writeSpec.commandHint
        attrMeta.put(an, entry)
    }

    // Sort attribute keys alphabetically (case-insensitive)
    List<String> sortedAttrKeys = new ArrayList<String>(attrMeta.keySet())
    sortedAttrKeys.sort { a, b -> a.compareToIgnoreCase(b) }
    Map<String, Map> sortedAttrs = new LinkedHashMap<String, Map>()
    for (String ak : sortedAttrKeys) {
        sortedAttrs.put(ak, attrMeta.get(ak))
    }

    // Driver Preferences / Settings: use authoritative local driver introspection schema when synced, else fallback probe cache
    Map<String, Map> prefsMap = new LinkedHashMap<String, Map>()
    List<Map> matchedDriverPrefs = null
    if (discoveredSchema != null && discoveredSchema.preferences instanceof List) {
        matchedDriverPrefs = (List<Map>) discoveredSchema.preferences
    } else {
        String schemaCacheKey = "${driverKey}:${prefProbeKeys.size()}:${prefProbeKeys.hashCode()}"
        matchedDriverPrefs = DRIVER_PREF_SCHEMA_CACHE.get(schemaCacheKey)
        if (matchedDriverPrefs == null) {
            matchedDriverPrefs = []
            for (String pk : prefProbeKeys) {
                if (SENSITIVE_ATTR_OR_PREF_PATTERN.matcher(pk).matches()) continue
                try {
                    String sType = dev.getSettingType(pk)
                    if (sType != null && !sType.toString().equalsIgnoreCase("password")) {
                        matchedDriverPrefs.add([key: pk, type: sType.toString().toLowerCase(), title: pk])
                    }
                } catch (Exception ignored) {}
            }
            if (DRIVER_PREF_SCHEMA_CACHE.size() > 256) DRIVER_PREF_SCHEMA_CACHE.clear()
            DRIVER_PREF_SCHEMA_CACHE.put(schemaCacheKey, matchedDriverPrefs)
        }
    }
    for (Map dp : matchedDriverPrefs) {
        String pk = dp.key.toString()
        try {
            def sVal = dev.getSetting(pk)
            prefsMap.put(pk, [
                value: normalizeSerializableValue(sVal),
                type : (dp.type ?: "text").toString()
            ])
        } catch (Exception e) {
            debugLog("Failed reading preference '${pk}' on device '${displayName}' (#${idStr}): ${e.message}")
        }
    }

    Map pwrInfo = detectDevicePowerInfo(dev, capabilities, stateRecMap)
    List<String> baseStateAttrs = (List<String>) (staticMeta.supportedStateAttrs ?: [])
    List<String> extraStateAttrs = []
    for (String stKey : stateRecMap.keySet()) {
        if (!stKey || (stKey in IGNORED_INTERNAL_ATTRS) || SENSITIVE_ATTR_OR_PREF_PATTERN.matcher(stKey).matches()) continue
        if (!baseStateAttrs.contains(stKey)) extraStateAttrs.add(stKey)
    }
    if (!extraStateAttrs.isEmpty()) extraStateAttrs.sort { a, b -> a.compareToIgnoreCase(b) }

    Map outRow = [
        id           : idStr,
        displayName  : displayName,
        label        : labelStr,
        name         : nameStr,
        room         : roomName ?: "Unassigned",
        driver       : driverName ?: "Unknown Driver",
        driverId     : drvIdPart,
        driverKey    : driverKey,
        variantKey   : variantKey,
        protocol     : protocol,
        powerSource  : pwrInfo.powerSource,
        batteryPct   : pwrInfo.batteryPct,
        status       : statusStr,
        disabled     : disabled,
        lastActivity : lastActEpoch,
        hasRefresh   : cmdMap.containsKey("refresh"),
        hasConfigure : cmdMap.containsKey("configure"),
        capabilities : capabilities,
        commands     : sortedCommands,
        stateAttrs   : baseStateAttrs,
        attributes   : sortedAttrs,
        preferences  : prefsMap
    ]
    if (!extraStateAttrs.isEmpty()) outRow.extraStateAttrs = extraStateAttrs
    if (defaultCurrentState) outRow.defaultCurrentState = defaultCurrentState
    return outRow
}

String inferPreferenceType(def val) {
    if (val instanceof Boolean) return "bool"
    if (val instanceof Integer || val instanceof Long) return "number"
    if (val instanceof Float || val instanceof Double || val instanceof BigDecimal) return "decimal"
    if (val instanceof List) return "enum"
    return "text"
}

Map buildFullMatrixBootstrapPayload(Boolean skipAttrCache = false, Collection<String> filterIds = null) {
    List<Object> allDevs = getAuthorizedDeviceList()
    List<String> prefKeys = getEffectivePreferenceKeyProbeList()
    Set<String> targetSet = (filterIds != null && !filterIds.isEmpty()) ? new HashSet<String>(filterIds.collect { it.toString() }) : null

    List<Map> deviceRows = []
    Set<String> roomSet = new LinkedHashSet<String>()
    Set<String> driverSet = new LinkedHashSet<String>()
    Set<String> protocolSet = new LinkedHashSet<String>()
    Set<String> capabilitySet = new LinkedHashSet<String>()
    Map<String, Map> globalAttrSchema = new LinkedHashMap<String, Map>()
    Map<String, Map> globalPrefSchema = new LinkedHashMap<String, Map>()
    Map<String, Map<String, Map>> driverPrefMetaMemo = new HashMap<String, Map<String, Map>>()
    Map<String, Map> driverCatalog = new LinkedHashMap<String, Map>()

    for (def dev : allDevs) {
        String idStr = dev?.id?.toString()?.trim()
        if (!idStr) continue
        if (targetSet != null && !targetSet.contains(idStr)) continue

        Map row = inspectSingleDevice(dev, prefKeys, skipAttrCache)
        String dKey = (row.driverKey ?: "").toString()
        String vKey = (row.variantKey ?: dKey).toString()
        List<String> rowCaps = (List<String>) (row.remove("capabilities") ?: [])
        List<Map> rowCmds = (List<Map>) (row.remove("commands") ?: [])
        List<String> rowStateAttrs = (List<String>) (row.remove("stateAttrs") ?: [])
        if (dKey && !driverCatalog.containsKey(dKey)) {
            driverCatalog.put(dKey, [
                capabilities: rowCaps,
                commands    : rowCmds,
                stateAttrs  : rowStateAttrs
            ])
        }

        if (row.room) roomSet.add(row.room.toString())
        if (row.driver) driverSet.add(row.driver.toString())
        if (row.protocol) protocolSet.add(row.protocol.toString())
        for (String cp : rowCaps) {
            capabilitySet.add(cp)
        }

        Map<String, Map> devAttrs = (Map<String, Map>) (row.attributes ?: [:])
        Map<String, Map> compactAttrs = new LinkedHashMap<String, Map>()
        for (Map.Entry<String, Map> ae : devAttrs.entrySet()) {
            String ak = ae.key
            Map av = ae.value
            if (av.writable != true) continue
            Map g = globalAttrSchema.get(ak)
            if (g == null) {
                g = [
                    key        : ak,
                    dataType   : av.dataType ?: "STRING",
                    unit       : av.unit ?: "",
                    writable   : true,
                    control    : av.control ?: "text",
                    options    : (av.options instanceof List) ? new LinkedHashSet<String>((List) av.options) : new LinkedHashSet<String>(),
                    min        : av.min,
                    max        : av.max,
                    step       : av.step,
                    commandHint: av.commandHint ?: "",
                    deviceCount: 1
                ]
                globalAttrSchema.put(ak, g)
            } else {
                g.deviceCount = ((Integer) g.deviceCount) + 1
                if (!g.unit && av.unit) g.unit = av.unit
                if (av.options instanceof Collection) {
                    ((Set<String>) g.options).addAll((Collection) av.options)
                }
            }
            Map cell = [v: av.value]
            String cellUnit = (av.unit ?: "").toString()
            if (cellUnit && cellUnit != (g.unit ?: "").toString()) {
                cell.u = cellUnit
            }
            compactAttrs.put(ak, cell)
        }
        row.attributes = compactAttrs

        String schemaLookupKey = "dev:${idStr}|${vKey}|${dKey}"
        Map<String, Map> rowPrefMetaByKey = driverPrefMetaMemo.get(schemaLookupKey)
        if (rowPrefMetaByKey == null) {
            rowPrefMetaByKey = new HashMap<String, Map>()
            Map rowDiscSchema = getDiscoveredSchemaForDevice(idStr, vKey, dKey)
            if (rowDiscSchema?.preferences instanceof List) {
                for (def pm : (List) rowDiscSchema.preferences) {
                    if (pm instanceof Map && ((Map) pm).key) rowPrefMetaByKey.put(((Map) pm).key.toString(), (Map) pm)
                }
            }
            driverPrefMetaMemo.put(schemaLookupKey, rowPrefMetaByKey)
        }

        Map<String, Map> devPrefs = (Map<String, Map>) (row.preferences ?: [:])
        Map<String, Object> compactPrefs = new LinkedHashMap<String, Object>()
        for (Map.Entry<String, Map> pe : devPrefs.entrySet()) {
            String nativePk = pe.key
            Map pv = pe.value
            String pType = (pv.type ?: "text").toString().toLowerCase()
            Map dMeta = rowPrefMetaByKey.get(nativePk)
            String rawTitle = (dMeta?.title ?: nativePk).toString()
            boolean isGenericParam = GENERIC_PARAM_KEY_PATTERN.matcher(nativePk).matches()
            String cleanTitle = isGenericParam ? normalizeSemanticPreferenceTitle(rawTitle, nativePk) : cleanSchemaText(rawTitle, 80)
            boolean hasSemanticTitle = isGenericParam && cleanTitle && !GENERIC_PARAM_KEY_PATTERN.matcher(cleanTitle).matches()
            String colKey = nativePk
            String colLabel = nativePk
            if (hasSemanticTitle) {
                String tSlug = EDGE_UNDERSCORE_PATTERN.matcher(SLUG_NON_ALNUM_PATTERN.matcher(cleanTitle.toLowerCase()).replaceAll("_")).replaceAll("")
                if (tSlug.length() > 30) tSlug = tSlug.substring(0, 30)
                String domSig = buildPreferenceDomainSignature(pType, dMeta)
                String hashHex = Integer.toUnsignedString("${cleanTitle.toLowerCase()}|${domSig}".hashCode(), 16)
                colKey = "gp_${tSlug ?: 'param'}_${hashHex}"
                colLabel = cleanTitle
            } else {
                Map existingCol = globalPrefSchema.get(colKey)
                if (existingCol != null && existingCol.type != pType) {
                    colKey = "${nativePk}__${pType}"
                    colLabel = "${nativePk} (${pType})"
                }
            }

            if (compactPrefs.containsKey(colKey)) {
                colKey = "${nativePk}__${pType}"
                colLabel = cleanTitle ? "${cleanTitle} (${nativePk})" : nativePk
            }

            Map gp = globalPrefSchema.get(colKey)
            if (gp == null) {
                Map<String, String> optMap = new LinkedHashMap<String, String>()
                if (dMeta?.options instanceof List) {
                    for (def o : (List) dMeta.options) {
                        if (o instanceof Map && ((Map) o).value != null) {
                            optMap.put(((Map) o).value.toString(), (((Map) o).label ?: ((Map) o).value).toString())
                        }
                    }
                }
                Set<String> nativeKeySet = new LinkedHashSet<String>()
                nativeKeySet.add(nativePk)
                globalPrefSchema.put(colKey, [
                    key        : colKey,
                    label      : colLabel,
                    type       : pType,
                    title      : (cleanTitle ?: rawTitle ?: nativePk).toString(),
                    isSemantic : hasSemanticTitle,
                    nativeKeys : nativeKeySet,
                    min        : dMeta?.min,
                    max        : dMeta?.max,
                    optMap     : optMap,
                    deviceCount: 1
                ])
            } else {
                gp.deviceCount = ((Integer) gp.deviceCount) + 1
                ((Set<String>) gp.nativeKeys).add(nativePk)
                if ((gp.title == null || gp.title == colKey) && cleanTitle) gp.title = cleanTitle.toString()
                if (gp.min == null && dMeta?.min != null) gp.min = dMeta.min
                if (gp.max == null && dMeta?.max != null) gp.max = dMeta.max
                if (dMeta?.options instanceof List) {
                    Map<String, String> optMap = (Map<String, String>) gp.optMap
                    for (def o : (List) dMeta.options) {
                        if (o instanceof Map && ((Map) o).value != null && !optMap.containsKey(((Map) o).value.toString())) {
                            optMap.put(((Map) o).value.toString(), (((Map) o).label ?: ((Map) o).value).toString())
                        }
                    }
                }
            }
            if (colKey == nativePk) {
                compactPrefs.put(colKey, pv.value)
            } else {
                compactPrefs.put(colKey, [v: pv.value, k: nativePk])
            }
        }
        row.preferences = compactPrefs
        deviceRows.add(row)
    }

    // Sort all filter & schema lists alphabetically (case-insensitive, Danish/Nordic A-Z, AE, OE, AA)
    List<String> sortedRooms = new ArrayList<String>(roomSet)
    sortedRooms.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
    List<String> sortedDrivers = new ArrayList<String>(driverSet)
    sortedDrivers.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
    List<String> sortedProtocols = new ArrayList<String>(protocolSet)
    sortedProtocols.sort { a, b -> a.compareToIgnoreCase(b) }
    List<String> sortedCapabilities = new ArrayList<String>(capabilitySet)
    sortedCapabilities.sort { a, b -> a.compareToIgnoreCase(b) }

    List<String> attrKeys = new ArrayList<String>(globalAttrSchema.keySet())
    attrKeys.sort { a, b -> a.compareToIgnoreCase(b) }
    List<Map> attrColumns = []
    for (String ak : attrKeys) {
        Map g = globalAttrSchema.get(ak)
        List<String> opts = new ArrayList<String>((Set<String>) g.options)
        opts.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
        g.options = opts
        attrColumns.add(g)
    }

    Map<String, Integer> semanticLabelCounts = new HashMap<String, Integer>()
    for (Map gp : globalPrefSchema.values()) {
        String lblNorm = (gp.label ?: gp.key ?: "").toString().trim().toLowerCase()
        if (lblNorm) semanticLabelCounts.put(lblNorm, (semanticLabelCounts.get(lblNorm) ?: 0) + 1)
    }

    List<Map> prefColumns = []
    for (Map gp : globalPrefSchema.values()) {
        Set<String> nSet = (Set<String>) gp.remove("nativeKeys")
        List<String> nList = (nSet != null) ? new ArrayList<String>(nSet) : []
        nList.sort { a, b -> nordicSortKey(a) <=> nordicSortKey(b) }
        gp.nativeKeys = nList
        String lblNorm = (gp.label ?: gp.key ?: "").toString().trim().toLowerCase()
        if (gp.isSemantic == true && (semanticLabelCounts.get(lblNorm) ?: 0) > 1 && !nList.isEmpty()) {
            String suffix = nList.take(2).join("/") + (nList.size() > 2 ? "/..." : "")
            gp.label = "${gp.label} (${suffix})".toString()
        }
        gp.remove("isSemantic")
        Map<String, String> optMap = (Map<String, String>) gp.remove("optMap")
        if (optMap != null && !optMap.isEmpty()) {
            List<Map> optsList = []
            for (Map.Entry<String, String> oe : optMap.entrySet()) {
                optsList.add([value: oe.key, label: oe.value])
            }
            optsList.sort { a, b ->
                int c = nordicSortKey(a.label) <=> nordicSortKey(b.label)
                return (c != 0) ? c : (nordicSortKey(a.value) <=> nordicSortKey(b.value))
            }
            gp.options = optsList
        }
        prefColumns.add(gp)
    }
    prefColumns.sort { a, b ->
        int c = nordicSortKey(a.label ?: a.key) <=> nordicSortKey(b.label ?: b.key)
        return (c != 0) ? c : (nordicSortKey(a.key) <=> nordicSortKey(b.key))
    }

    return [
        ok                  : true,
        appId               : app.id,
        appLabel            : app.getLabel() ?: "Hub Bulk Updater",
        version             : APP_VERSION,
        epoch               : now(),
        defaultPacingMs     : getDefaultPacingMs(),
        autoConfigurePrefs  : (settings?.autoConfigurePrefs == true),
        totalAuthorizedCount: allDevs.size(),
        syncedDriverVersions: getSyncedDriverVersionsMap(),
        driverCatalog       : driverCatalog,
        devices             : deviceRows,
        schema              : [
            attributeColumns : attrColumns,
            preferenceColumns: prefColumns
        ],
        filters             : [
            rooms       : sortedRooms,
            drivers     : sortedDrivers,
            protocols   : sortedProtocols,
            capabilities: sortedCapabilities
        ],
        undoHistory         : getUndoHistorySummaryList()
    ]
}
