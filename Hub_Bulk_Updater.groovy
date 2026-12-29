import groovy.transform.Field
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern

#include rcHubBulkUpdater.HubBulkUpdaterInspector
#include rcHubBulkUpdater.HubBulkUpdaterExecutor
#include rcHubBulkUpdater.HubBulkUpdaterUI
#include rcHubBulkUpdater.HubBulkUpdaterMatrixUI
#include rcHubBulkUpdater.HubBulkUpdaterMatrixJS
#include rcHubBulkUpdater.HubBulkUpdaterActionsJS

@Field static ConcurrentHashMap<String, String> STATIC_ASSET_CACHE = new ConcurrentHashMap<String, String>()
@Field static ConcurrentHashMap<String, List<Map>> DRIVER_PREF_SCHEMA_CACHE = new ConcurrentHashMap<String, List<Map>>()
@Field static ConcurrentHashMap<String, Map> DRIVER_STATIC_META_CACHE = new ConcurrentHashMap<String, Map>()
@Field static final String APP_VERSION = "1.1.0"
@Field static final String STATIC_BUNDLE_VERSION = "hbu45"
@Field static final int MAX_UNDO_SNAPSHOTS = 15
@Field static final int MAX_UNDO_HISTORY_STATE_BYTES = 49152
@Field static final int MAX_DRIVER_SCHEMA_STATE_BYTES = 65536

@Field static final List<Map> DEVICE_POOL_CATALOG = [
    [input: "allWildcardDevices",  cap: "capability.*",                      title: "All Devices"],
    [input: "actuatorDevices",     cap: "capability.actuator",               title: "Actuators"],
    [input: "sensorDevices",       cap: "capability.sensor",                 title: "Sensors"],
    [input: "switchDevices",       cap: "capability.switch",                 title: "Switches"],
    [input: "thermostatDevices",   cap: "capability.thermostat",             title: "Thermostats"],
    [input: "shadeDevices",        cap: "capability.windowShade",            title: "Window Shades"],
    [input: "lockDevices",         cap: "capability.lock",                   title: "Locks"],
    [input: "buttonDevices",       cap: "capability.pushableButton",         title: "Buttons"],
    [input: "notificationDevices", cap: "capability.notification",           title: "Notification Devices"]
]

@Field static final Pattern LIB_MARKER_PATTERN = ~/ \/\/ library marker [A-Za-z0-9_.:-]+, line \d+/
@Field static final Pattern LINE_EDGE_WS_PATTERN = ~/(?m)^[ \t]+|[ \t]+$/
@Field static final Pattern BLANK_LINES_PATTERN = ~/\r?\n(?:\r?\n)+/
@Field static final Pattern LOG_TOKEN_REDACT_PATTERN = Pattern.compile('(?i)(access_token|editor_key|token|api_key|authorization|secret|password)(\\s*[=:]\\s*)(Bearer\\s+)?([^\\s&",;\'\\}]+)')
@Field static final Pattern SAFE_PREF_KEY_PATTERN = ~/^[A-Za-z][A-Za-z0-9_]{0,63}$/
@Field static final Pattern SAFE_ID_TOKEN_PATTERN = ~/^[A-Za-z0-9_-]{1,64}$/
@Field static final Pattern NUMERIC_LITERAL_PATTERN = ~/^-?\d+(?:\.\d+)?$/
@Field static final Pattern SENSITIVE_ATTR_OR_PREF_PATTERN = ~/(?i).*(token|password|secret|apikey|api_key|credential|authkey).*/
@Field static final Pattern HTML_TAG_STRIP_PATTERN = ~/<[^>]+>/
@Field static final Pattern MULTI_WS_COLLAPSE_PATTERN = ~/\s+/
@Field static final Pattern NON_NUMERIC_STRIP_PATTERN = ~/[^0-9.-]/
@Field static final Pattern GENERIC_PARAM_KEY_PATTERN = ~/(?i)^(?:config_?param|param(?:eter)?|zwave_?param|zigbee_?param|pref(?:erence)?|setting)_?\d+[a-z]?$/
@Field static final Pattern PREF_TITLE_LEAD_NUM_PATTERN = ~/(?i)^(?:\[\s*(?:param(?:eter)?\s*)?#?\s*\d+\s*\]\s*|\(\s*(?:param(?:eter)?\s*)?#?\s*\d+\s*\)\s*|param(?:eter)?\s*#?\s*\d+\s*[:.\-\)\]]\s*|#\s*\d+\s*[:.\-]\s*|\d+\s*[:.\)]\s*)+/
@Field static final Pattern PREF_TITLE_TRAIL_NUM_PATTERN = ~/(?i)(?:\s*[\-\u2013\u2014]\s*default\s*:.*$|\s*\(\s*(?:param(?:eter)?\s*#?\s*\d+|#\s*\d+|default\s*:[^)]*)\s*\)\s*$|\s*\[\s*(?:param(?:eter)?\s*#?\s*\d+|#\s*\d+|default\s*:[^\]]*)\s*\]\s*$)+/
@Field static final Pattern SLUG_NON_ALNUM_PATTERN = ~/[^\p{L}\p{N}]+/
@Field static final Pattern EDGE_UNDERSCORE_PATTERN = ~/^_+|_+$/
@Field static final Pattern GATE_PREF_KEY_PATTERN = ~/(?i).*(advanced|options|enable).*/

@Field static final Set<String> IGNORED_INTERNAL_ATTRS = [
    "checkInterval", "color", "DeviceWatch-DeviceStatus", "DeviceWatch-Enroll", "healthStatus", "hubAccessToken", "mobileDeviceId"
] as Set

@Field static final List<String> COMMON_DRIVER_PREFERENCE_KEYS = [
    "autoOff",
    "autoOffTime",
    "buttonCount",
    "colorPrestaging",
    "colorStaging",
    "colorTransitionTime",
    "debugEnable",
    "debugLogging",
    "defaultLevel",
    "descriptionTextEnable",
    "dimmerRate",
    "enableDebug",
    "enableDesc",
    "enableInfo",
    "enableTrace",
    "energyReport",
    "fadeRate",
    "fadeTime",
    "flashRate",
    "humidityOffset",
    "humidityThreshold",
    "illuminanceThreshold",
    "indicatorStatus",
    "ledColor",
    "ledIndicator",
    "ledMode",
    "levelPrestaging",
    "levelStaging",
    "levelTransitionTime",
    "localControl",
    "localProtection",
    "logEnable",
    "luxThreshold",
    "maxLevel",
    "minLevel",
    "motionRetrigger",
    "motionSensitivity",
    "motionTimeout",
    "pollInterval",
    "powerReport",
    "powerRestore",
    "powerRestoreMode",
    "powerThreshold",
    "presetLevel",
    "rampRate",
    "relayMode",
    "remoteProtection",
    "reportInterval",
    "smartBulbMode",
    "switchType",
    "tempOffset",
    "tempReport",
    "tempUnit",
    "transitionTime",
    "txtEnable",
    "wakeUpInterval"
]

definition(
    name: "Hub Bulk Updater",
    namespace: "rcHubBulkUpdater",
    author: "Rasmus Christiansen",
    description: "Side-by-side UI2 device matrix to compare editable attributes, dynamic driver preferences, Rooms & Default Current States, execute client-paced bulk updates, run bulk commands, and roll back via 1-click Undo.",
    category: "Utility",
    menu: "Apps",
    version: "1.1.0",
    iconUrl: "",
    iconX2Url: "",
    installOnOpen: true,
    singleInstance: true,
    oauth: true
)

preferences {
    page(name: "mainPage")
    page(name: "configPage")
}

mappings {
    path("/matrix") { action: [GET: "handleRenderMatrix"] }
    path("/api/asset") { action: [GET: "handleApiStaticAsset"] }
    path("/api/bootstrap") { action: [GET: "handleApiBootstrap"] }
    path("/api/devices/refresh") { action: [POST: "handleApiRefreshDevices"] }
    path("/api/bulk/apply") { action: [POST: "handleApiBulkApply"] }
    path("/api/bulk/command") { action: [POST: "handleApiBulkCustomCommand"] }
    path("/api/undo/rollback") { action: [POST: "handleApiUndoRollback"] }
    path("/api/drivers/syncSchemas") { action: [POST: "handleApiSyncDriverSchemas"] }
}

// ============================================================================
// LOGGING, TOKEN SECURITY & LIFECYCLE
// ============================================================================

Boolean isDebugEnabled() {
    return (settings?.enableDebug == true)
}

Boolean isInfoEnabled() {
    return (settings?.enableInfo != false)
}

String sanitizeLogMessage(def rawMsg) {
    if (rawMsg == null) return ""
    String s = rawMsg.toString()
    s = LOG_TOKEN_REDACT_PATTERN.matcher(s).replaceAll('$1$2[REDACTED]')
    String tok = (state?.accessToken ?: "").toString()
    if (tok && tok.length() >= 8) s = s.replace(tok, "[REDACTED]")
    String edKey = (state?.editorKey ?: "").toString()
    if (edKey && edKey.length() >= 8) s = s.replace(edKey, "[REDACTED]")
    return s
}

void infoLog(String msg) {
    if (isInfoEnabled()) log.info "[Hub Bulk Updater #${app.id}] ${sanitizeLogMessage(msg)}"
}

void debugLog(String msg) {
    if (isDebugEnabled()) log.debug "[Hub Bulk Updater #${app.id}] ${sanitizeLogMessage(msg)}"
}

void warnLog(String msg) {
    log.warn "[Hub Bulk Updater #${app.id}] ${sanitizeLogMessage(msg)}"
}

void errorLog(String msg) {
    log.error "[Hub Bulk Updater #${app.id}] ${sanitizeLogMessage(msg)}"
}

void logsOff() {
    app.updateSetting("enableDebug", [value: "false", type: "bool"])
    infoLog("Debug logging automatically disabled after 30 minutes.")
}

String nordicSortKey(def raw) {
    String s = (raw ?: "").toString().toLowerCase()
    if (s.indexOf((int) 0x00E6) < 0 && s.indexOf((int) 0x00F8) < 0 && s.indexOf((int) 0x00E5) < 0) return s
    return s.replace("\u00E6", "\uE001").replace("\u00F8", "\uE002").replace("\u00E5", "\uE003")
}

Boolean isTokenMatch(String expectedToken, String providedToken) {
    if (!expectedToken || !providedToken) return false
    byte[] a = expectedToken.getBytes("UTF-8")
    byte[] b = providedToken.getBytes("UTF-8")
    if (a.length != b.length) return false
    int diff = 0
    for (int i = 0; i < a.length; i++) {
        diff |= (a[i] ^ b[i])
    }
    return (diff == 0)
}

Boolean isConstantTimeTokenValid(String providedToken) {
    return isTokenMatch(state?.accessToken as String, providedToken)
}

Boolean isEditorKeyValid(String providedKey) {
    return isTokenMatch(state?.editorKey as String, providedKey)
}

Boolean ensureAccessToken() {
    if (state.accessToken) return true
    try {
        createAccessToken()
        if (state.accessToken) debugLog("Generated initial OAuth access token.")
        return (state.accessToken != null)
    } catch (Exception e) {
        warnLog("OAuth is not enabled in Apps Code for Hub Bulk Updater (${sanitizeLogMessage(e.message)})")
        return false
    }
}

void ensureInitialInstallDefaults() {
    if (!state.editorKey) {
        state.editorKey = UUID.randomUUID().toString().replace("-", "")
    }
    if (settings?.defaultPacingMs == null) {
        app.updateSetting("defaultPacingMs", [value: 75, type: "number"])
    }
    if (settings?.enableInfo == null) {
        app.updateSetting("enableInfo", [value: "true", type: "bool"])
    }
}

void installed() {
    infoLog("Installed v${APP_VERSION}")
    ensureAccessToken()
    ensureInitialInstallDefaults()
    initialize()
}

void updated() {
    infoLog("Updated configuration (v${APP_VERSION})")
    unschedule("logsOff")
    if (isDebugEnabled()) {
        runIn(1800, "logsOff")
    }
    DRIVER_PREF_SCHEMA_CACHE.clear()
    DRIVER_STATIC_META_CACHE.clear()
    initialize()
}

void initialize() {
    ensureInitialInstallDefaults()
    pruneStaleStaticCaches()
    scheduleStaticPrewarm(1)
}

void uninstalled() {
    try { unschedule() } catch (Exception e) { debugLog("Uninstall unschedule note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try { unsubscribe() } catch (Exception e) { debugLog("Uninstall unsubscribe note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try { removeAllInUseGlobalVar() } catch (Exception e) { debugLog("Uninstall globalVar note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try {
        new ArrayList(getChildApps() ?: []).each { def ch ->
            if (ch?.id != null) deleteChildApp(ch.id as Long)
        }
    } catch (Exception e) { debugLog("Uninstall childApps note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    try {
        new ArrayList(getChildDevices() ?: []).each { def dev ->
            if (dev?.deviceNetworkId) deleteChildDevice(dev.deviceNetworkId.toString())
        }
    } catch (Exception e) { debugLog("Uninstall childDevices note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
    STATIC_ASSET_CACHE.clear()
    DRIVER_PREF_SCHEMA_CACHE.clear()
    DRIVER_STATIC_META_CACHE.clear()
    try { state.clear() } catch (Exception e) { debugLog("Uninstall state note: ${sanitizeLogMessage(e.message ?: e.class.simpleName)}") }
}

void pruneStaleStaticCaches() {
    String prefix = "${STATIC_BUNDLE_VERSION}:"
    STATIC_ASSET_CACHE.keySet().removeIf { String k -> k != null && !k.startsWith(prefix) }
    if (DRIVER_PREF_SCHEMA_CACHE.size() > 256) DRIVER_PREF_SCHEMA_CACHE.clear()
    if (DRIVER_STATIC_META_CACHE.size() > 256) DRIVER_STATIC_META_CACHE.clear()
}

void appButtonHandler(String btn) {
    if (btn == "regenerateTokenBtn") {
        try {
            createAccessToken()
            state.editorKey = UUID.randomUUID().toString().replace("-", "")
            infoLog("Regenerated OAuth access token and editor key.")
        } catch (Exception e) {
            warnLog("Failed to regenerate OAuth token: ${sanitizeLogMessage(e.message)}")
        }
    }
}

// ============================================================================
// STATIC ASSET CACHE & HELPERS
// ============================================================================

String stripLibraryMarkers(String s) {
    return s ? LIB_MARKER_PATTERN.matcher(s).replaceAll("") : ""
}

String compactStaticAsset(String raw) {
    if (!raw) return ""
    String cleaned = stripLibraryMarkers(raw)
    cleaned = LINE_EDGE_WS_PATTERN.matcher(cleaned).replaceAll("")
    cleaned = BLANK_LINES_PATTERN.matcher(cleaned).replaceAll("\n")
    return cleaned.trim()
}

String getCachedStaticString(String cacheKey, Closure<String> generator) {
    String fullKey = "${STATIC_BUNDLE_VERSION}:${cacheKey}"
    String hit = STATIC_ASSET_CACHE.get(fullKey)
    if (hit != null) return hit
    if (STATIC_ASSET_CACHE.size() >= 16) pruneStaleStaticCaches()
    String built = compactStaticAsset(generator.call())
    STATIC_ASSET_CACHE.put(fullKey, built)
    return built
}

void scheduleStaticPrewarm(int delaySec = 1) {
    runIn(Math.max(1, delaySec), "prewarmStaticCaches")
}

Boolean isStaticCacheWarm() {
    return STATIC_ASSET_CACHE.containsKey("${STATIC_BUNDLE_VERSION}:sharedCssBlock") &&
           STATIC_ASSET_CACHE.containsKey("${STATIC_BUNDLE_VERSION}:parentDashboardBundleJs") &&
           STATIC_ASSET_CACHE.containsKey("${STATIC_BUNDLE_VERSION}:configPageCssBlock") &&
           STATIC_ASSET_CACHE.containsKey("${STATIC_BUNDLE_VERSION}:configPageBundleJs")
}

void ensureStaticPrewarmScheduled(int delaySec = 1) {
    if (!isStaticCacheWarm()) {
        scheduleStaticPrewarm(delaySec)
    }
}

void prewarmStaticCaches() {
    getSharedCssBlock()
    getParentDashboardBundleJs()
    getConfigPageCssBlock()
    getConfigPageBundleJs()
    debugLog("Static asset caches prewarmed (${STATIC_BUNDLE_VERSION}).")
}

String safeInlineJson(def obj) {
    return groovy.json.JsonOutput.toJson(obj)
        .replace("</script>", "<\\/script>")
        .replace("</", "<\\/")
        .replace("\u2028", "\\u2028")
        .replace("\u2029", "\\u2029")
}

String getStaticAssetApiUrl(String key) {
    if (!state.accessToken) return ""
    return "/apps/api/${app.id}/api/asset?k=${URLEncoder.encode(key, 'UTF-8')}&v=${STATIC_BUNDLE_VERSION}&access_token=${URLEncoder.encode(state.accessToken.toString(), 'UTF-8')}"
}

// ============================================================================
// OAUTH REST API HANDLERS
// ============================================================================

private String extractProvidedOAuthToken() {
    String qp = (params?.access_token ?: "").toString().trim()
    if (qp) return qp
    Map hdrs = (request?.headers instanceof Map) ? (Map) request.headers : [:]
    for (Map.Entry entry : hdrs.entrySet()) {
        if (entry.key != null && entry.key.toString().equalsIgnoreCase("Authorization")) {
            def rawVal = entry.value
            String hVal = (rawVal instanceof Collection)
                ? (((Collection) rawVal).find { it != null }?.toString() ?: "")
                : (rawVal?.toString() ?: "")
            hVal = hVal.trim()
            if (hVal.regionMatches(true, 0, "Bearer ", 0, 7)) {
                return hVal.substring(7).trim()
            }
        }
    }
    return ""
}

private Map parseJsonBody() {
    try {
        if (request?.JSON instanceof Map) return (Map) request.JSON
        String raw = request?.body?.toString()?.replaceFirst("^\uFEFF", "")?.trim()
        if (raw) {
            def parsed = new groovy.json.JsonSlurper().parseText(raw)
            if (parsed instanceof Map) return (Map) parsed
        }
    } catch (Exception e) {
        debugLog("Failed parsing JSON request body: ${e.message}")
    }
    return [:]
}

private def rejectUnauthorized(String endpointName) {
    warnLog("Rejected unauthorized request to ${endpointName}")
    return render(status: 401, contentType: "application/json; charset=utf-8", data: groovy.json.JsonOutput.toJson([ok: false, error: "Unauthorized"]))
}

private def rejectForbiddenEditor(String endpointName) {
    warnLog("Rejected write request with missing/invalid editor_key on ${endpointName}")
    return render(status: 403, contentType: "application/json; charset=utf-8", data: groovy.json.JsonOutput.toJson([ok: false, error: "Forbidden — valid editor_key required"]))
}

private Boolean checkWriteEditorKey(Map body = null) {
    String hdrKey = ""
    try {
        def hdrs = request?.headers
        if (hdrs instanceof Map) {
            def found = hdrs.find { k, v -> k?.toString()?.equalsIgnoreCase("X-Editor-Key") }?.value
            hdrKey = ((found instanceof List) ? (found ? found[0]?.toString() : "") : (found?.toString() ?: "")).trim()
        }
    } catch (Exception ignored) {}
    String provided = ((body?.editor_key ?: hdrKey) ?: "").toString().trim()
    return isEditorKeyValid(provided)
}

private def jsonResponse(Map payload, int statusCode = 200) {
    return render(status: statusCode, contentType: "application/json; charset=utf-8", data: groovy.json.JsonOutput.toJson(payload))
}

def handleApiStaticAsset() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) {
        return render(status: 401, contentType: "text/plain; charset=utf-8", data: "Unauthorized")
    }
    String k = (params?.k ?: "").toString().trim()
    Map<String, String> immHeaders = ["Cache-Control": "private, max-age=31536000, immutable"]
    switch (k) {
        case "parent_css":
            return render(contentType: "text/css; charset=utf-8", headers: immHeaders, data: getSharedCssBlock())
        case "parent_js":
            return render(contentType: "application/javascript; charset=utf-8", headers: immHeaders, data: getParentDashboardBundleJs())
        case "config_css":
            return render(contentType: "text/css; charset=utf-8", headers: immHeaders, data: getConfigPageCssBlock())
        case "config_js":
            return render(contentType: "application/javascript; charset=utf-8", headers: immHeaders, data: getConfigPageBundleJs())
        default:
            return render(status: 404, contentType: "text/plain; charset=utf-8", data: "Not found")
    }
}

def handleApiBootstrap() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/bootstrap")
    Boolean skipCache = (params?.skipCache?.toString()?.toLowerCase() in ["1", "true"])
    return jsonResponse(buildFullMatrixBootstrapPayload(skipCache))
}

def handleApiSyncDriverSchemas() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/drivers/syncSchemas")
    Map body = parseJsonBody()
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/drivers/syncSchemas")
    Map res = syncDiscoveredDriverSchemas(body)
    return jsonResponse(res, res.ok ? 200 : 400)
}

def handleApiRefreshDevices() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/devices/refresh")
    Map body = parseJsonBody()
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/devices/refresh")

    List rawIds = (body?.deviceIds instanceof List) ? (List) body.deviceIds : []
    int limit = Math.min(rawIds.size(), 250)
    Map<String, Object> authMap = (limit > 1) ? getAuthorizedDevicesById() : null
    Set<String> seenIds = new HashSet<String>()
    int refreshed = 0

    for (int i = 0; i < limit; i++) {
        String idStr = rawIds[i]?.toString()?.trim()
        if (!idStr || !seenIds.add(idStr)) continue
        def dev = (authMap != null) ? authMap.get(idStr) : findAuthorizedDeviceById(idStr)
        if (dev == null) continue
        try {
            if (dev.hasCommand("refresh")) {
                dev.refresh()
                refreshed++
            }
        } catch (Exception ex) {
            String dName = (dev.displayName ?: dev.label ?: dev.name ?: "Device").toString().trim()
            warnLog("Device '${dName}' (#${idStr}) refresh() failed: ${ex.message}")
        }
    }
    return jsonResponse([ok: true, refreshedCount: refreshed, requestedCount: rawIds.size()])
}

def handleApiBulkApply() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/bulk/apply")
    Map body = parseJsonBody()
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/bulk/apply")
    Map res = executeBulkChangesPayload(body)
    return jsonResponse(res, res.ok ? 200 : 400)
}

def handleApiBulkCustomCommand() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/bulk/command")
    Map body = parseJsonBody()
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/bulk/command")
    Map res = executeBulkCustomCommandPayload(body)
    return jsonResponse(res, res.ok ? 200 : 400)
}

def handleApiUndoRollback() {
    if (!isConstantTimeTokenValid(extractProvidedOAuthToken())) return rejectUnauthorized("/api/undo/rollback")
    Map body = parseJsonBody()
    if (!checkWriteEditorKey(body)) return rejectForbiddenEditor("/api/undo/rollback")
    Boolean planOnly = (body?.planOnly == true)
    Map res = rollbackUndoSnapshotPayload((body?.id ?: "").toString().trim(), planOnly)
    return jsonResponse(res, res.ok ? 200 : 400)
}
