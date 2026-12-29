library(
    name: "HubBulkUpdaterUI",
    namespace: "rcHubBulkUpdater",
    author: "Rasmus Christiansen",
    category: "Utility",
    description: "Standard PrimeVue/UI2 Main Page, Automatic Device Pool Sync, Shared UI2 CSS/JS Prelude, and Config Page for Hub Bulk Updater."
)

// ============================================================================
// SHARED UI2 PRIMEVUE HEAD, CSS & JS PRELUDE (ALIGNED ACROSS ALL 4 APPS)
// ============================================================================

String getSharedBootstrapHeadLinks() {
    return """<meta name="referrer" content="same-origin"><link rel="stylesheet" href="/ui2/css/vue-hub2.min.css">"""
}

String getCriticalAntiFoucCss() {
    return getCachedStaticString("criticalAntiFoucCss") {
        '''
:root, [data-theme="light"], [data-hubitat-theme="light"] {
  --bg-primary: var(--surface-card, #ffffff);
  --surface-overlay-fb: var(--surface-overlay, var(--surface-card, #ffffff));
  --text-primary: var(--text-color, #212529);
  --text-secondary: var(--text-color-secondary, #6c757d);
  --border-color: var(--surface-border, #dee2e6);
  --th-sticky-bg: #f8f9fa;
  --th-sticky-hover-bg: #eef0f4;
  --th-sticky-sorted-bg: color-mix(in srgb, var(--primary-color, #3f51b5) 12%, #ffffff);
}
[data-theme="dark"], [data-hubitat-theme="dark"] {
  --bg-primary: var(--surface-card, #1e1e24);
  --surface-overlay-fb: var(--surface-overlay, var(--surface-card, #1e1e24));
  --text-primary: var(--text-color, #dedede);
  --text-secondary: var(--text-color-secondary, #9ca3af);
  --border-color: var(--surface-border, #383842);
  --th-sticky-bg: #26262e;
  --th-sticky-hover-bg: #2f2f3a;
  --th-sticky-sorted-bg: color-mix(in srgb, var(--primary-color, #818cf8) 20%, #1e1e24);
}
.mdl-card { min-height: unset !important; height: auto !important; background: transparent !important; border: none !important; box-shadow: none !important; padding: 0 !important; margin: 0 !important; width: 100% !important; max-width: 100% !important; overflow: visible !important; }
.mdl-card__supporting-text, .mdl-grid:not(.rc-config-section-card) { padding: 0 !important; margin: 0 !important; width: 100% !important; max-width: 100% !important; box-sizing: border-box !important; overflow: visible !important; }
.page-content, .content, .mdl-layout__content { padding-top: 0 !important; margin-top: 0 !important; }
.mdl-cell, [class*="mdl-cell--"] { padding-left: 0 !important; padding-right: 0 !important; margin: 0 !important; width: 100% !important; max-width: 100% !important; box-sizing: border-box !important; overflow: visible !important; }
div[style*="pre-wrap"] { white-space: normal !important; }
.native-config-hidden, a[href*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn), button[name*="toConfigPage"], button[name*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn), input[name*="toConfigPage"], .mdl-cell:has(a[href*="configPage"]:not(#topGearConfigBtn):not(#openConfigPageBtn)):not(:has(#dataCollectionProxyCard)), .mdl-cell:has([name*="toConfigPage"]):not(:has(#dataCollectionProxyCard)), .mdl-cell:has(.rc-seed-marker):not(:has(#dataCollectionProxyCard)), .mdl-cell:has(input[name*="devicePoolConfiguredFlag"]):not(:has(#dataCollectionProxyCard)), .mdl-card:has(.rc-seed-marker):not(:has(#dataCollectionProxyCard)) { display: none !important; visibility: hidden !important; height: 0 !important; margin: 0 !important; padding: 0 !important; }
div.capability, .mdl-cell.capability, .rc-config-section-card div.capability, .rc-config-section-card .mdl-cell.capability { position: fixed !important; left: -9999px !important; top: -9999px !important; width: 320px !important; height: 24px !important; opacity: 0 !important; pointer-events: none !important; z-index: -1 !important; }
.rc-help-popup { visibility: hidden; opacity: 0; pointer-events: none; position: absolute; }
.rc-modal-overlay:not(.rc-modal-open) { display: none !important; }
'''
    }
}

String renderParentPageHeadStyles() {
    String cssUrl = getStaticAssetApiUrl("parent_css")
    if (cssUrl) {
        return """${getSharedBootstrapHeadLinks()}<style class="rc-critical-style">${getCriticalAntiFoucCss()}</style><link rel="stylesheet" href="${cssUrl}">"""
    }
    return """${getSharedBootstrapHeadLinks()}<style class="rc-theme-style">${getSharedCssBlock()}</style>"""
}

String getSharedCssBlock() {
    return getCachedStaticString("sharedCssBlock") {
        getCriticalAntiFoucCss() + "\n" + '''
a.p-button, a.p-button:hover, a.p-button:visited, .mdl-card a.p-button, .mdl-card a.p-button:hover, .mdl-card a.p-button:visited { text-decoration: none !important; }
html body .rc-hub-topbar :is(a, button, span).p-button,
html body .rc-hub-topbar :is(a, button, span).p-button:hover,
html body .rc-hub-topbar :is(a, button, span).p-button:visited,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:hover,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:focus,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:active,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button:visited,
html body .rc-hub-topbar :is(a, button, span).p-button.p-button-text.home-page-icon-button .p-button-icon {
  color: var(--hubitat-control-text, var(--text-color, var(--text-primary, #363636))) !important;
  text-decoration: none !important;
}
#divAppUISettings #rcBackToParentLink { color: var(--primary-color, #3f51b5) !important; background: transparent !important; border: none !important; box-shadow: none !important; text-decoration: none !important; display: inline-flex; align-items: center; justify-content: center; cursor: pointer; }
#divAppUISettings #rcBackToParentLink > i { pointer-events: none; }
.p-inputtext, .p-dropdown-label, .p-dropdown-item, .p-button, .p-component { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; }
input.p-inputtext { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; }
.p-dropdown { cursor: pointer; user-select: none; display: inline-flex !important; align-items: center !important; position: relative; margin: 0 !important; box-sizing: border-box !important; vertical-align: middle; }
.p-dropdown .p-dropdown-label { flex: 1 1 auto; width: 1%; display: block !important; align-self: center !important; height: auto !important; margin: 0 !important; padding-right: 0 !important; border: 0 none !important; background: transparent !important; outline: none !important; box-shadow: none !important; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; cursor: pointer; line-height: 1.25 !important; }
.p-dropdown .p-dropdown-trigger { display: flex !important; align-items: center !important; justify-content: center !important; align-self: stretch !important; flex-shrink: 0; width: 2.5rem; margin: 0 !important; color: var(--text-secondary); }
.p-dropdown-panel { max-width: calc(100vw - 24px) !important; box-sizing: border-box; }
.p-dropdown-panel .p-dropdown-items { margin: 0 !important; padding: 0.25rem 0 !important; list-style-type: none !important; }
.p-dropdown-panel .p-dropdown-item { cursor: pointer; padding: 0.625rem 1rem; margin: 0; border: 0 none; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; white-space: normal; word-break: break-word; overflow-wrap: anywhere; }
.rc-pv-dropdown-compact { height: 2.4rem !important; min-height: 2.4rem !important; border-radius: 1.5rem !important; width: auto !important; min-width: 150px !important; max-width: min(380px, 100%) !important; flex-shrink: 0; align-items: center !important; }
.rc-pv-dropdown-compact .p-dropdown-label { width: auto !important; flex: 1 1 auto !important; height: auto !important; align-self: center !important; padding: 0 0.25rem 0 0.875rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; line-height: 1.25 !important; color: var(--text-color, var(--text-primary)) !important; }
.rc-pv-dropdown-compact .p-dropdown-trigger { width: 2rem !important; }
.rc-pv-dropdown-cell { height: 2.25rem !important; min-height: 2.25rem !important; width: 100% !important; min-width: 5.5rem !important; max-width: none !important; flex-shrink: 0; align-items: center !important; background: var(--surface-card, var(--bg-primary)) !important; border: 1px solid var(--surface-border, var(--border-color)) !important; border-radius: 1.5rem !important; box-shadow: none !important; }
.rc-pv-dropdown-cell .p-dropdown-label { width: auto !important; flex: 1 1 auto !important; height: auto !important; align-self: center !important; padding: 0 0.25rem 0 0.75rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 0.875rem !important; font-weight: 400 !important; line-height: 1.25 !important; color: var(--text-color, var(--text-primary)) !important; }
.rc-pv-dropdown-cell .p-dropdown-trigger { width: 1.875rem !important; }
.rc-pv-opt-inner { display: inline-flex; align-items: center; gap: 0.5rem; min-width: 0; max-width: 100%; vertical-align: middle; }
.rc-pv-opt-txt { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.p-dropdown-panel .p-dropdown-item .rc-pv-opt-txt { white-space: normal; word-break: break-word; overflow: visible; text-overflow: clip; }
.rc-pv-opt-ico { width: 1rem; text-align: center; font-size: 0.875rem; flex-shrink: 0; }
.p-inputswitch.p-inputswitch-fixed-width { flex-shrink: 0; }
.p-inputswitch.p-disabled { opacity: 0.5; pointer-events: none; cursor: not-allowed; }
.p-inputswitch .p-inputswitch-input { position: absolute; top: 0; left: 0; width: 100%; height: 100%; opacity: 0; z-index: 2; margin: 0; padding: 0; cursor: pointer; }
html body .p-inputswitch.p-highlight .p-inputswitch-slider { background: var(--primary-color, #3f51b5) !important; background-color: var(--primary-color, #3f51b5) !important; }
.rc-pv-switch-label { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 1rem; font-weight: 400; color: var(--text-primary); line-height: 1.4; }
.rc-help-trigger { position: relative; display: inline-flex; align-items: center; justify-content: center; color: var(--text-color-secondary, var(--text-secondary)); cursor: pointer; line-height: 1; outline: none; overflow: visible !important; margin-left: 0.375rem; transition: color 0.12s ease; }
.rc-help-trigger:hover, .rc-help-trigger:focus-visible, .rc-help-trigger.rc-help-open { color: var(--primary-color, #3f51b5); }
.rc-help-trigger.p-button { margin-left: 0; }
.rc-help-popup { visibility: hidden; opacity: 0; position: absolute; left: 0; bottom: calc(100% + 8px); width: 340px; max-width: calc(100vw - 24px); background-color: var(--surface-overlay-fb, var(--surface-card, #ffffff)); color: var(--text-color, var(--text-primary, #212529)); border: 1px solid var(--surface-border, var(--border-color, #dee2e6)); border-radius: var(--border-radius, 0.375rem); padding: 0.75rem 1rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 400; line-height: 1.45; box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.16); z-index: 99999; pointer-events: none; transition: opacity 0.15s ease, visibility 0.15s ease; white-space: normal; text-align: left; }
.rc-topbar-help-popup { left: auto !important; right: 0 !important; bottom: auto !important; top: calc(100% + 8px) !important; width: 460px !important; max-width: calc(100vw - 24px) !important; }
.rc-help-trigger:hover .rc-help-popup, .rc-help-trigger:focus .rc-help-popup, .rc-help-trigger.rc-help-open .rc-help-popup { visibility: visible !important; opacity: 1 !important; pointer-events: auto !important; }
html.rc-help-portal-ready .rc-help-popup { display: none !important; }
.rc-help-portal { position: fixed; z-index: 2147483000; background-color: var(--surface-overlay-fb, var(--surface-card, #ffffff)); color: var(--text-color, var(--text-primary, #212529)); border: 1px solid var(--surface-border, var(--border-color, #dee2e6)); border-radius: var(--border-radius, 0.375rem); padding: 0.75rem 1rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 400; line-height: 1.45; box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.16); display: none; text-align: left; white-space: normal; pointer-events: auto; max-height: calc(100vh - 24px); overflow-y: auto; }
[data-theme="dark"] .rc-help-portal, [data-hubitat-theme="dark"] .rc-help-portal, [data-theme="dark"] .rc-help-popup, [data-hubitat-theme="dark"] .rc-help-popup { box-shadow: 0 4px 18px 0 rgba(0, 0, 0, 0.42); }
.rc-help-portal code, .rc-help-popup code { font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; font-size: 0.75rem; padding: 0.125rem 0.375rem; border-radius: 0.25rem; background: var(--surface-ground, rgba(128, 128, 128, 0.14)); border: 1px solid var(--surface-border, rgba(128, 128, 128, 0.22)); }
.rc-hub-topbar, .rc-hub-topbar-actions, .rc-hub-topbar .home-page-icon-button, #topGearConfigBtn, .rc-topbar-help-trigger { position: relative !important; z-index: 500 !important; pointer-events: auto !important; }
.rc-hub-topbar .home-page-icon-button > .p-button-icon, .rc-hub-topbar .home-page-icon-button > .p-button-label { pointer-events: none; }
.reliability-center:has(.rc-hub-topbar), .mdl-cell:has(.rc-hub-topbar) { position: relative !important; z-index: 500 !important; }
details.hubitat-accordion { overflow: visible; }
details.hubitat-accordion > summary { cursor: pointer; padding: 1.25rem; user-select: none; outline: none; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.75rem; list-style: none !important; font-size: 1.25rem; font-weight: 700; color: var(--text-primary); }
details.hubitat-accordion > summary::-webkit-details-marker, details.hubitat-accordion > summary::marker { display: none !important; content: "" !important; }
details.hubitat-accordion[open] > summary { padding-bottom: 0.75rem; }
.rc-accordion-body { padding: 0 1.25rem 1.25rem 1.25rem; display: flex; flex-direction: column; gap: 0.75rem; width: 100%; box-sizing: border-box; }
.hubitat-summary-right { display: flex; align-items: center; gap: 0.75rem; margin-left: auto; flex-wrap: wrap; }
.hubitat-accordion-icon { font-size: 0.875rem; color: var(--text-secondary); width: 1rem; text-align: center; display: inline-flex; align-items: center; justify-content: center; flex-shrink: 0; transition: transform 0.18s ease; }
details.hubitat-accordion[open] > summary > .hubitat-accordion-icon, details.hubitat-accordion[open] > summary > .hubitat-summary-right > .hubitat-accordion-icon { transform: rotate(180deg); }
.reliability-healthy-icon { background-color: color-mix(in srgb, var(--green-500, #22c55e) 15%, transparent); color: var(--green-700, #15803d); }
[data-theme="dark"] .reliability-healthy-icon, [data-hubitat-theme="dark"] .reliability-healthy-icon { background-color: color-mix(in srgb, var(--green-400, #4ade80) 20%, transparent); color: var(--green-400, #4ade80); }
.rc-modal-overlay { position: fixed; inset: 0; height: 100%; width: 100%; left: 0; top: 0; display: none; align-items: center; justify-content: center; z-index: 100000; pointer-events: auto; }
.rc-modal-overlay.rc-modal-open { display: flex !important; }
.rc-sensor-mini-btn { font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; padding: 0 1rem !important; height: 2.4rem !important; min-height: 2.4rem !important; border-radius: 1.5rem !important; white-space: nowrap !important; width: auto !important; min-width: 0 !important; }
.rc-meta-pill { display: inline-flex; align-items: center; justify-content: center; vertical-align: middle; gap: 0.375rem; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif); font-size: 0.875rem; font-weight: 500; padding: 0.25rem 0.75rem; border-radius: 999px; white-space: nowrap; line-height: 1.25; border: 1px solid var(--surface-border, var(--border-color)); background: var(--surface-ground, rgba(128, 128, 128, 0.08)); color: var(--text-color, var(--text-primary)); max-width: none; box-sizing: border-box; }
.rc-meta-pill i { font-size: 0.875rem; line-height: 1; display: inline-flex; align-items: center; opacity: 0.85; flex-shrink: 0; }
.rc-meta-pill span { line-height: 1.25; }
details.hubitat-accordion > summary .hubitat-summary-right .rc-meta-pill { max-width: 100%; white-space: normal; height: auto; border-radius: 0.75rem; }
#dataCollectionProxyCard { flex-wrap: wrap; }
#dataCollectionProxyCard > .flex-1 { min-width: 8.5rem; }
.rc-meta-room.is-unassigned { opacity: 0.62; font-style: italic; }
.hbu-btn-tip-wrap { display: inline-flex; align-items: center; }
.hbu-btn-tip-wrap:has(> button:disabled), .hbu-btn-tip-wrap.is-disabled-wrap { cursor: not-allowed; }
.hbu-btn-tip-wrap > button:disabled, .hbu-btn-tip-wrap.is-disabled-wrap > button { pointer-events: none !important; }
''' + "\n" + getMatrixExtraCssBlock()
    }
}

String getSharedJsPrelude() {
    return getCachedStaticString("sharedJsPrelude") {
        '''
function escapeHtml(s){return s!==null&&s!==undefined?String(s).replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;").replace(/'/g,"&#039;"):"";}
function byId(id){return document.getElementById(id);}
function mkEl(t,c){var e=document.createElement(t);if(c)e.className=c;return e;}
function ensurePvOutsideListeners(){if(window._pvDropdownOutsideBound)return;window._pvDropdownOutsideBound=true;document.addEventListener("click",function(e){document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(dd){if(!dd.contains(e.target)&&(!dd._pvPanel||!dd._pvPanel.contains(e.target))&&dd._pvClose)dd._pvClose();});},true);document.addEventListener("keydown",function(e){var k=e&&(e.key||e.code||"");if(k==="Escape"||k==="Esc"||(e&&e.keyCode===27)){var openDds=document.querySelectorAll(".p-dropdown.p-overlay-open");if(openDds.length>0){e.preventDefault();e.stopPropagation();openDds.forEach(function(dd){if(dd._pvClose)dd._pvClose();});}}},true);window.addEventListener("resize",function(){document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(dd){if(dd._pvPosition)dd._pvPosition();});});window.addEventListener("scroll",function(e){document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(dd){if(dd._pvPanel&&e&&e.target&&dd._pvPanel.contains(e.target))return;if(dd._pvPosition)dd._pvPosition();});},true);}
window.initHubitatPrimeSwitches=function(rootEl){var root=rootEl||document;if(!window._pvSwitchFormFlushBound){window._pvSwitchFormFlushBound=true;document.addEventListener("submit",function(){document.querySelectorAll(".p-inputswitch").forEach(function(sw){if(sw._pvSyncState)sw._pvSyncState();});},true);}root.querySelectorAll("label.mdl-switch").forEach(function(swLabel){if(swLabel.closest&&swLabel.closest(".capability,.rc-cfg-picker-box"))return;var cb=swLabel.querySelector('input[type="checkbox"]');if(!cb)return;var txtEl=swLabel.querySelector(".mdl-switch__label"),labelHtml=txtEl?txtEl.innerHTML:"",rowWrap=mkEl("div","flex align-items-center py-1"),isChecked=Boolean(cb.checked),isDisabled=Boolean(cb.disabled),pvSwitch=mkEl("div","p-inputswitch p-component p-inputswitch-fixed-width mr-3"+(isChecked?" p-highlight":"")+(isDisabled?" p-disabled":""));pvSwitch.setAttribute("data-pc-name","inputswitch");pvSwitch.setAttribute("data-pc-section","root");pvSwitch.style.position="relative";cb.classList.remove("mdl-switch__input");cb.classList.add("p-inputswitch-input");cb.setAttribute("role","switch");cb.setAttribute("aria-checked",isChecked?"true":"false");var slider=mkEl("span","p-inputswitch-slider");swLabel.parentNode.insertBefore(rowWrap,swLabel);swLabel.querySelectorAll('input[type="hidden"]').forEach(function(hid){rowWrap.appendChild(hid);});pvSwitch.appendChild(cb);pvSwitch.appendChild(slider);rowWrap.appendChild(pvSwitch);if(labelHtml){var newLbl=mkEl("label","ml-1 cursor-pointer pl-2 rc-pv-switch-label"+(isDisabled?" is-disabled":""));if(cb.id)newLbl.setAttribute("for",cb.id);newLbl.innerHTML=labelHtml;rowWrap.appendChild(newLbl);}swLabel.remove();});root.querySelectorAll(".p-inputswitch").forEach(function(pvSwitch){if(pvSwitch._pvSwitchBound||(pvSwitch.closest&&pvSwitch.closest(".rc-cfg-picker-box")))return;pvSwitch._pvSwitchBound=true;var cb=pvSwitch.querySelector('input[type="checkbox"]');if(!cb)return;function syncHiddenBoolInputs(checked){var rawNm=String(cb.getAttribute("name")||cb.getAttribute("id")||""),lbIdx=rawNm.indexOf("["),rbIdx=rawNm.lastIndexOf("]"),settingKey=(lbIdx>0&&rbIdx>lbIdx)?rawNm.substring(lbIdx+1,rbIdx):rawNm;if(!settingKey)return;var valStr=checked?"true":"false";document.querySelectorAll('input[type="hidden"][name="settings['+settingKey+']"],input[type="hidden"][name="'+settingKey+'"]').forEach(function(hid){hid.value=valStr;hid.setAttribute("value",valStr);});}function sync(){var c=Boolean(cb.checked),d=Boolean(cb.disabled);pvSwitch.classList.toggle("p-highlight",c);pvSwitch.classList.toggle("p-disabled",d);pvSwitch.setAttribute("data-p-highlight",c?"true":"false");cb.setAttribute("aria-checked",c?"true":"false");syncHiddenBoolInputs(c);}pvSwitch._pvSyncState=sync;cb.addEventListener("change",sync);cb.addEventListener("click",function(){setTimeout(sync,0);});sync();});};
window._rcPvChevronSvg='<svg width="14" height="14" viewBox="0 0 14 14" fill="none" xmlns="http://www.w3.org/2000/svg" class="p-icon p-dropdown-trigger-icon" aria-hidden="true"><path d="M7.017 10.4a.8.8 0 0 1-.56-.23L1.14 4.85a.75.75 0 0 1 1.13-1.1l4.75 4.72 4.75-4.72a.75.75 0 1 1 1.13 1.06L7.58 10.13a.8.8 0 0 1-.56.27Z" fill="currentColor"/></svg>';
window.initHubitatPrimeDropdowns=function(rootEl){var root=rootEl||document;ensurePvOutsideListeners();document.querySelectorAll(".p-dropdown-panel").forEach(function(p){if(p._pvOwnerSelect&&!document.body.contains(p._pvOwnerSelect)&&p.parentNode)p.parentNode.removeChild(p);});function renderOptContent(elTarget,opt){if(!opt){elTarget.textContent="";return;}var ico=opt.getAttribute?String(opt.getAttribute("data-icon")||"").trim():"",icls=opt.getAttribute?String(opt.getAttribute("data-icon-cls")||"").trim():"";if(ico&&/^[a-z0-9 -]+$/i.test(ico)){var clsOk=(icls&&/^[a-z0-9 _-]+$/i.test(icls))?(" "+icls):"";elTarget.innerHTML='<span class="rc-pv-opt-inner"><i class="fa-regular '+ico+clsOk+' rc-pv-opt-ico" aria-hidden="true"></i><span class="rc-pv-opt-txt">'+escapeHtml(opt.textContent||"")+"</span></span>";}else{elTarget.textContent=opt.textContent||"";}}root.querySelectorAll("select.rc-pv-select").forEach(function(sel){if(sel.multiple||sel.getAttribute("data-pv-skip")==="1")return;if(sel._pvDropdown){if(sel._pvSync)sel._pvSync();return;}var isCompact=sel.classList.contains("rc-pv-select-compact"),isCell=sel.classList.contains("rc-pv-select-cell"),isHdr=sel.classList.contains("rc-pv-select-bulk"),sizeCls=isCell?"rc-pv-dropdown-cell":(isHdr?"rc-pv-dropdown-bulk":(isCompact?"rc-pv-dropdown-compact":"w-full")),dd=mkEl("div","p-dropdown p-component p-inputwrapper p-inputwrapper-filled border-round-3xl "+sizeCls),labelSpan=mkEl("span","p-dropdown-label p-inputtext"),triggerDiv=mkEl("div","p-dropdown-trigger"),panel=mkEl("div","p-dropdown-panel p-component"),itemsWrapper=mkEl("div","p-dropdown-items-wrapper"),ul=mkEl("ul","p-dropdown-items"),renderedSig="";dd.style.position="relative";labelSpan.setAttribute("tabindex","0");labelSpan.setAttribute("role","combobox");labelSpan.setAttribute("aria-haspopup","listbox");labelSpan.setAttribute("aria-expanded","false");if(sel.getAttribute("aria-label"))labelSpan.setAttribute("aria-label",sel.getAttribute("aria-label"));triggerDiv.innerHTML=window._rcPvChevronSvg;dd.appendChild(labelSpan);dd.appendChild(triggerDiv);panel.style.cssText="display:none;position:fixed;z-index:100025";panel._pvOwnerSelect=sel;itemsWrapper.style.cssText="max-height:260px;overflow-y:auto";ul.setAttribute("role","listbox");itemsWrapper.appendChild(ul);panel.appendChild(itemsWrapper);document.body.appendChild(panel);sel.classList.add("p-hidden-accessible");sel.style.display="none";sel.parentNode.insertBefore(dd,sel.nextSibling);sel._pvDropdown=dd;dd._pvPanel=panel;function getOptSig(){var parts=[];for(var i=0;i<sel.options.length;i++){var op=sel.options[i];parts.push(op.value+"::"+op.textContent+"::"+(op.getAttribute("data-icon")||"")+"::"+(op.getAttribute("data-icon-cls")||""));}return parts.join("|");}function syncFromSelect(){var o=sel.options[sel.selectedIndex]||sel.options[0];renderOptContent(labelSpan,o);dd.classList.toggle("p-disabled",Boolean(sel.disabled));dd.classList.toggle("is-filled",sel.getAttribute("data-pv-unit")!=="1"&&(sel.classList.contains("is-filled")||((isHdr||isCell)&&sel.value!==""&&sel.value!=="all")));if(dd.classList.contains("p-overlay-open")&&renderedSig!==getOptSig())rebuildItems();}function rebuildItems(){ul.innerHTML="";renderedSig=getOptSig();Array.prototype.forEach.call(sel.options,function(opt,idx){var isSel=(idx===sel.selectedIndex),li=mkEl("li","p-dropdown-item"+(isSel?" p-highlight":"")+(opt.disabled?" p-disabled":""));li.setAttribute("role","option");li.setAttribute("aria-selected",isSel?"true":"false");renderOptContent(li,opt);li.addEventListener("mousedown",function(e){e.preventDefault();});li.addEventListener("click",function(e){e.preventDefault();e.stopPropagation();if(opt.disabled)return;var changed=(sel.selectedIndex!==idx||sel.value!==opt.value);closePanel();if(changed){sel.selectedIndex=idx;sel.value=opt.value;syncFromSelect();sel.dispatchEvent(new Event("change",{bubbles:true}));}else syncFromSelect();});ul.appendChild(li);});}function positionPanel(){var r=dd.getBoundingClientRect(),sb=window.innerHeight-r.bottom-12,sa=r.top-12,maxAvail=Math.max(120,window.innerWidth-24),minW=Math.min(maxAvail,isCell?Math.max(r.width,136):(isHdr?Math.max(r.width,148):Math.max(r.width,160)));panel.style.minWidth=minW+"px";panel.style.maxWidth=maxAvail+"px";var pw=Math.min(maxAvail,Math.max(minW,panel.offsetWidth||minW));panel.style.left=Math.min(r.left,Math.max(12,window.innerWidth-pw-12))+"px";if(sb<180&&sa>sb){panel.style.top="auto";panel.style.bottom=(window.innerHeight-r.top+4)+"px";}else{panel.style.bottom="auto";panel.style.top=(r.bottom+4)+"px";}}function openPanel(){if(sel.disabled)return;document.querySelectorAll(".p-dropdown.p-overlay-open").forEach(function(o){if(o!==dd&&o._pvClose)o._pvClose();});rebuildItems();panel.style.display="block";dd.classList.add("p-focus","p-overlay-open","p-inputwrapper-focus");labelSpan.setAttribute("aria-expanded","true");positionPanel();var aLi=ul.querySelector(".p-dropdown-item.p-highlight");if(aLi&&aLi.scrollIntoView)aLi.scrollIntoView({block:"nearest"});}function closePanel(){panel.style.display="none";dd.classList.remove("p-focus","p-overlay-open","p-inputwrapper-focus");labelSpan.setAttribute("aria-expanded","false");}dd._pvClose=closePanel;dd._pvPosition=positionPanel;sel._pvSync=syncFromSelect;dd.addEventListener("click",function(e){e.preventDefault();e.stopPropagation();if(dd.classList.contains("p-overlay-open"))closePanel();else openPanel();});labelSpan.addEventListener("keydown",function(e){if(e.key==="Enter"||e.key===" "||e.key==="ArrowDown"){e.preventDefault();if(!dd.classList.contains("p-overlay-open"))openPanel();}else if(e.key==="Escape")closePanel();});sel.addEventListener("change",syncFromSelect);syncFromSelect();});};
window.commitHubitatAppFormNow=function(appId){if(!appId)return Promise.resolve(false);var targetId=String(appId);try{document.querySelectorAll(".p-inputswitch").forEach(function(sw){if(sw._pvSyncState)sw._pvSyncState();});var bp=new URLSearchParams(),form=byId("formApp")||document.querySelector('form[action*="/installedapp/"]')||document.querySelector("form"),fId=form?form.querySelector('input[name="id"]'):null;if(form&&form.tagName==="FORM"&&(!fId||String(fId.value)===targetId)){new FormData(form).forEach(function(v,k){if(typeof v==="string")bp.append(k,v);});}else{(form||document).querySelectorAll("input[name],select[name],textarea[name]").forEach(function(el){if(el.disabled||!el.name)return;if((el.type==="checkbox"||el.type==="radio")&&!el.checked)return;bp.append(el.name,String(el.value||""));});}bp.set("id",targetId);var nextBtn=form?form.querySelector('#btnNext,button[name="_action_next"],input[name="_action_next"]'):byId("btnNext"),updBtn=form?form.querySelector('#Done,button[name="_action_update"],input[name="_action_update"]'):byId("Done");if(nextBtn&&!updBtn){bp.delete("_action_update");bp.set(nextBtn.getAttribute("name")||"_action_next",nextBtn.getAttribute("value")||"Next");if(!bp.get("formAction"))bp.set("formAction","next");}else{if(!bp.get("formAction"))bp.set("formAction","update");if(!bp.get("_action_update"))bp.set("_action_update","Done");}return fetch("/installedapp/update/json",{method:"POST",credentials:"same-origin",headers:{"Accept":"application/json, text/javascript, */*; q=0.01","Content-Type":"application/x-www-form-urlencoded; charset=UTF-8","X-Requested-With":"XMLHttpRequest"},body:bp.toString()}).then(function(r){return Boolean(r&&r.ok&&(!r.redirected||!r.url||r.url.indexOf("/login")===-1));}).catch(function(err){if(typeof console!=="undefined"&&console.warn)console.warn("[Hub Bulk Updater] Form commit failed:",err&&err.message?err.message:err);return false;});}catch(e){if(typeof console!=="undefined"&&console.warn)console.warn("[Hub Bulk Updater] Form commit exception:",e&&e.message?e.message:e);return Promise.resolve(false);}};
window.bindRcHelpPopups=function(){if(window._rcHelpTriggersBound)return;window._rcHelpTriggersBound=true;document.documentElement.classList.add("rc-help-portal-ready");var portal=null,activeTrig=null,pinned=false,hideTimer=null,SEL=".rc-help-trigger,[data-hover-html]";function ensurePortal(){if(portal&&portal.parentNode)return portal;portal=byId("rcGlobalHelpPortal");if(!portal){portal=mkEl("div","rc-help-portal p-overlaypanel p-component surface-overlay border-1 surface-border border-round");portal.id="rcGlobalHelpPortal";portal.setAttribute("role","tooltip");document.body.appendChild(portal);}return portal;}function getHtml(t){if(!t)return null;var ah=t.getAttribute("data-hover-html");if(ah)return ah;var s=t.querySelector(".rc-help-popup");return s?s.innerHTML:null;}function posPortal(trig){var p=ensurePortal(),src=trig.querySelector?trig.querySelector(".rc-help-popup"):null,cw=Number(trig.getAttribute("data-help-width")||0),isTop=trig.classList.contains("rc-topbar-help-trigger")||Boolean(src&&src.classList.contains("rc-topbar-help-popup")),maxW=cw>0?cw:(isTop?460:350);p.style.width=Math.min(maxW,Math.max(220,window.innerWidth-24))+"px";p.style.visibility="hidden";p.style.display="block";var pr=p.getBoundingClientRect(),tr=trig.getBoundingClientRect(),left=Math.max(12,Math.min(isTop?(tr.right-pr.width):tr.left,window.innerWidth-pr.width-12)),top;if(isTop){top=tr.bottom+8;if(top+pr.height>window.innerHeight-12)top=Math.max(12,window.innerHeight-pr.height-12);}else if(tr.top-pr.height-8>=12){top=tr.top-pr.height-8;}else{top=Math.min(Math.max(12,window.innerHeight-pr.height-12),tr.bottom+8);}p.style.left=Math.round(left)+"px";p.style.top=Math.round(top)+"px";p.style.visibility="visible";}function showHelp(trig,pinIt){if(!trig)return;var h=getHtml(trig);if(!h)return;clearTimeout(hideTimer);var p=ensurePortal();if(!pinIt&&activeTrig!==trig)pinned=false;if(activeTrig!==trig||p.style.display==="none")p.innerHTML=h;if(activeTrig&&activeTrig!==trig)activeTrig.classList.remove("rc-help-open");activeTrig=trig;if(pinIt){pinned=true;trig.classList.add("rc-help-open");}posPortal(trig);}function hideHelp(){clearTimeout(hideTimer);if(activeTrig)activeTrig.classList.remove("rc-help-open");activeTrig=null;pinned=false;if(portal){portal.style.display="none";portal.innerHTML="";}}window.hideRcHelpPortal=hideHelp;function schedHide(){if(pinned)return;clearTimeout(hideTimer);hideTimer=setTimeout(hideHelp,130);}document.addEventListener("mouseover",function(e){var t=e.target&&e.target.closest?e.target.closest(SEL):null,inP=e.target&&e.target.closest?e.target.closest("#rcGlobalHelpPortal"):null;if(t)showHelp(t,false);else if(inP)clearTimeout(hideTimer);});document.addEventListener("mouseout",function(e){var fT=e.target&&e.target.closest?e.target.closest(SEL):null,fP=e.target&&e.target.closest?e.target.closest("#rcGlobalHelpPortal"):null;if(!fT&&!fP)return;var rel=e.relatedTarget,tT=rel&&rel.closest?rel.closest(SEL):null,tP=rel&&rel.closest?rel.closest("#rcGlobalHelpPortal"):null;if(tT===activeTrig||tP)return;schedHide();});document.addEventListener("focusin",function(e){var t=e.target&&e.target.closest?e.target.closest(SEL):null;if(t)showHelp(t,false);});document.addEventListener("focusout",function(e){var t=e.target&&e.target.closest?e.target.closest(SEL):null;if(t)schedHide();});document.addEventListener("click",function(e){var trig=e.target&&e.target.closest?e.target.closest(".rc-help-trigger"):null,inP=e.target&&e.target.closest?e.target.closest("#rcGlobalHelpPortal"):null;if(inP)return;if(trig){e.preventDefault();e.stopPropagation();if(activeTrig===trig&&pinned)hideHelp();else showHelp(trig,true);}else hideHelp();});document.addEventListener("keydown",function(e){if(e.key==="Escape")hideHelp();});window.addEventListener("scroll",function(e){if(!activeTrig||!portal||portal.style.display==="none")return;if(e&&e.target&&portal.contains(e.target))return;if(!document.body.contains(activeTrig)){hideHelp();return;}posPortal(activeTrig);},true);window.addEventListener("resize",function(){if(!activeTrig||!portal||portal.style.display==="none")return;if(!document.body.contains(activeTrig)){hideHelp();return;}posPortal(activeTrig);});};window.bindRcHelpPopups();
'''
    }
}

// ============================================================================
// MAIN PAGE (STANDARD UI2 TOPBAR + 3 KPI CARDS + EMBEDDED DEVICE MATRIX)
// ============================================================================

Map mainPage(Map params = null) {
    debugLog("mainPage loaded.")
    Boolean oauthActive = ensureAccessToken()
    ensureInitialInstallDefaults()
    ensureStaticPrewarmScheduled(1)

    List<Object> authDevs = getAuthorizedDeviceList()
    int devCount = authDevs.size()
    Boolean inlinePoolSync = !isDevicePoolConfigured() || (params?.syncDevices?.toString() == "1")

    Set<String> roomNames = new LinkedHashSet<String>()
    Set<String> driverNames = new LinkedHashSet<String>()
    for (def d : authDevs) {
        try {
            String rn = (d?.getRoomName() ?: "").toString().trim()
            if (rn) roomNames.add(rn)
        } catch (Exception ignored) {}
        try {
            String dn = (d?.getTypeName() ?: "").toString().trim()
            if (dn) driverNames.add(dn)
        } catch (Exception ignored) {}
    }

    List<Map> undoList = getUndoHistorySummaryList()

    dynamicPage(name: "mainPage", title: "", install: true, uninstall: true) {
        if (inlinePoolSync) {
            section {
                paragraph """${renderParentPageHeadStyles()}<div class="rc-seed-marker native-config-hidden" style="display:none!important;"></div>"""
                input "devicePoolConfiguredFlag", "bool", title: "", defaultValue: true, width: 12
                DEVICE_POOL_CATALOG.each { Map cat ->
                    input(
                        name: cat.input as String,
                        type: cat.cap as String,
                        title: cat.title as String,
                        multiple: true,
                        required: false,
                        hideWhenEmpty: true,
                        width: 12
                    )
                }
            }
        }

        section {
            StringBuilder topHtml = new StringBuilder(16384)
            topHtml.append(renderAppHeaderOverview(!inlinePoolSync))
            if (!oauthActive) {
                topHtml.append(stripLibraryMarkers("""
<div class="reliability-center w-full"><div class="surface-card border-1 surface-border border-round-lg p-3 mb-3 flex align-items-center gap-3">
  <span class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem p-tag p-tag-warning" aria-hidden="true"><i class="fa-regular fa-triangle-exclamation text-xl"></i></span>
  <div class="text-sm line-height-3"><strong>OAuth Setup Required:</strong> To enable live Matrix updates, go to <em>Developer Tools &rarr; Apps Code</em>, open <strong>Hub Bulk Updater</strong>, click the <strong>OAuth</strong> button in the top toolbar, and click <strong>Update</strong>.</div>
</div></div>
"""))
            }
            topHtml.append(renderTopProxyKpiCards(devCount, roomNames.size(), driverNames.size(), undoList))
            paragraph topHtml.toString()

            href name: "toConfigPage",
                 title: "Bulk Updater Settings",
                 page: "configPage",
                 description: ""

            paragraph renderMainPageMatrixAndAccordions(devCount, undoList.size(), inlinePoolSync)
        }
    }
}

String renderAppHeaderOverview(Boolean includeHeadStyles = true) {
    String headBlock = includeHeadStyles ? renderParentPageHeadStyles() : ""
    return stripLibraryMarkers("""
${headBlock}
<div class="reliability-center w-full">
  <div class="rc-hub-topbar flex justify-content-end align-items-center mb-3">
    <div class="rc-hub-topbar-actions flex flex-wrap gap-2">
      <span class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button flex-shrink-0 rc-help-trigger rc-topbar-help-trigger" tabindex="0" aria-label="Overview &amp; Quick Guide" data-pc-name="button" data-pc-section="root">
        <span class="p-button-icon fa-regular fa-circle-question" data-pc-section="icon"></span>
        <span class="p-button-label" data-pc-section="label">&nbsp;</span>
        <span class="rc-help-popup rc-topbar-help-popup surface-card border-1 surface-border border-round-lg p-3">
          <span class="block font-semibold text-base text-900 mb-2">Overview &amp; Quick Guide</span>
          <span class="block text-sm text-600 line-height-3 mb-2">Inspect, compare, and mass-update Room assignments, Default Current States, editable device attributes, custom commands, and driver preferences (including dynamic per-model <code>configParam##</code> settings with automatic driver <code>updated()</code> hardware sync) across groups of devices directly in the embedded Device Matrix.</span>
          <ol class="mt-2 pt-2 pl-4 mb-0 text-sm text-900 line-height-3 border-top-1 surface-border">
            <li class="mb-1"><strong>Device, Power Source &amp; Dynamic Driver Discovery:</strong> Built-in and custom driver preferences (sampled per hardware/firmware variant and per device on dynamic drivers, with title-aware hardware-safe <code>configParam##</code> grouping), enum options, custom attribute setters, Hubitat Rooms, Default Current States, and battery vs. mains power icons are discovered automatically across your hub. Click <strong>Configure</strong> (or the top-right gear icon) to adjust default mesh pacing, auto-<code>configure()</code> behavior, or logging.</li>
            <li class="mb-1"><strong>In-Header Matrix Filtering, Sorting &amp; Column Scoping:</strong> Switch between <strong>Attributes Only</strong> (default), <strong>Both Attributes &amp; Preferences</strong>, <strong>Driver Preferences Only</strong>, and <strong>Rooms, Default State &amp; Commands</strong> (which lists every device on your hub—including sensor, button, and notification-only drivers—for bulk Room assignment, Default Current State selection, and custom commands) in the <strong>Device Matrix</strong> header, filter directly inside each column header (<strong>Selected Only</strong> under Select, <strong>Search / Category / Protocol</strong> under <strong>Device</strong>, <strong>Room</strong> including <strong>No Room</strong> under <strong>Room</strong>, <strong>Default State</strong> including <strong>No Default State</strong> under <strong>Default State</strong>, <strong>Driver / Capability</strong> under <strong>Driver</strong>, and value/range filters under every Attribute and Preference column), and click any column title to sort.</li>
            <li class="mb-1"><strong>Click-to-Copy, Room &amp; Default State Assignment, Range Validation &amp; Smart Diff Skip:</strong> Click any <strong>Device</strong> or <strong>Driver</strong> cell to copy all of that device's values into the always-visible bottom update row, or click any individual <strong>Room</strong>, <strong>Default State</strong>, attribute, or preference cell to copy just that value (numeric inputs show valid ranges and highlight out-of-bounds values live). Leave untouched fields blank, then click <strong>Review &amp; Bulk Update</strong> — devices that already match the target value are skipped automatically (with an optional force re-send toggle), preference saves invoke each driver's <code>updated()</code> hardware lifecycle (including 2-stage dynamic preferences), and approved updates run one line at a time with live progress. Use <strong>Reload</strong> for an instant zero-radio database read (showing progress right inside the button), or expand <strong>Advanced</strong> for <strong>Poll Hardware</strong> (over-the-air <code>refresh()</code> polling with confirmation) and <strong>Run Command</strong>.</li>
            <li><strong>1-Click Undo History:</strong> Every approved <strong>Review &amp; Bulk Update</strong> batch automatically captures a pre-change snapshot (including previous Room assignments, Default Current States, attributes, and preferences) so you can revert it under <strong>Undo History</strong>.</li>
          </ol>
        </span>
      </span>
      <a href="/hub/fileManager" target="_blank" class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button app-button-link flex-shrink-0" title="Open Hubitat File Manager" aria-label="Open Hubitat File Manager" data-pc-name="button" data-pc-section="root">
        <span class="p-button-icon fa-regular fa-folder-tree" data-pc-section="icon"></span>
        <span class="p-button-label" data-pc-section="label">&nbsp;</span>
      </a>
      <button type="button" id="topGearConfigBtn" class="p-button p-component p-button-icon-only p-button-rounded p-button-text home-page-icon-button flex-shrink-0" title="Bulk Updater Settings" aria-label="Bulk Updater Settings" data-pc-name="button" data-pc-section="root">
        <span class="p-button-icon fa-regular fa-gear" data-pc-section="icon"></span>
        <span class="p-button-label" data-pc-section="label">&nbsp;</span>
      </button>
    </div>
  </div>
</div>
""")
}

String renderTopProxyKpiCards(int devCount, int roomCount, int driverCount, List<Map> undoList) {
    int undoCount = undoList ? undoList.size() : 0
    int pacing = getDefaultPacingMs()
    String autoCfgTxt = (settings?.autoConfigurePrefs == true) ? "Auto-configure on pref update enabled" : "Manual configure() on pref update"
    String undoSubInitial = "No updates recorded yet &middot; up to ${MAX_UNDO_SNAPSHOTS} saved"
    if (undoCount > 0) {
        Map latest = undoList[0]
        int lCnt = (latest?.deviceCount instanceof Number) ? ((Number) latest.deviceCount).intValue() : 0
        String timePart = "recent"
        try {
            long ts = (latest?.createdAt instanceof Number) ? ((Number) latest.createdAt).longValue() : 0L
            if (ts > 0L) {
                TimeZone tz = location?.timeZone ?: TimeZone.getDefault()
                Date dObj = new Date(ts)
                String dayKey = dObj.format("yyyy-MM-dd", tz)
                String nowKey = new Date().format("yyyy-MM-dd", tz)
                timePart = (dayKey == nowKey) ? dObj.format("HH:mm", tz) : dObj.format("MMM d HH:mm", tz)
            }
        } catch (Exception ignored) {}
        undoSubInitial = "Latest: ${timePart} (${lCnt} device${lCnt == 1 ? '' : 's'}) &middot; up to ${MAX_UNDO_SNAPSHOTS} saved"
    }
    return stripLibraryMarkers("""
<div class="reliability-center w-full">
  <div class="grid mb-2">
    <div class="col-12 lg:col-4">
      <section id="dataCollectionProxyCard" class="surface-card border-1 surface-border border-round-lg p-3 h-full flex flex-wrap align-items-center gap-3">
        <span class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem reliability-healthy-icon" aria-hidden="true">
          <i class="fa-regular fa-circle-check text-xl"></i>
        </span>
        <div class="flex-1 min-w-0">
          <div id="kpiAuthorizedDevCnt" class="text-2xl font-semibold">${devCount}</div>
          <div class="font-medium">Hub devices</div>
          <div id="kpiDeviceSubSummary" class="text-sm text-600 mt-1">${roomCount} room${roomCount == 1 ? '' : 's'} &middot; ${driverCount} driver${driverCount == 1 ? '' : 's'}</div>
        </div>
        <button type="button" id="openConfigPageBtn" class="p-button p-component reliability-action-button p-button-rounded px-3 white-space-nowrap flex-shrink-0">
          <span class="p-button-icon p-button-icon-left fa-regular fa-sliders-up"></span>
          <span class="p-button-label">Configure</span>
        </button>
      </section>
    </div>
    <div class="col-12 lg:col-4">
      <section class="surface-card border-1 surface-border border-round-lg p-3 h-full flex align-items-center gap-3">
        <span class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem p-tag p-tag-warning" aria-hidden="true">
          <i class="fa-regular fa-sliders text-xl"></i>
        </span>
        <div class="flex-1 min-w-0">
          <div id="kpiEditableFieldsCnt" class="text-2xl font-semibold">&mdash;</div>
          <div class="font-medium">Editable fields</div>
          <div id="kpiEditableFieldsSub" class="text-sm text-600 mt-1">Discovering attributes &amp; driver preferences...</div>
        </div>
      </section>
    </div>
    <div class="col-12 lg:col-4">
      <section class="surface-card border-1 surface-border border-round-lg p-3 h-full flex align-items-center gap-3">
        <span class="flex align-items-center justify-content-center border-circle flex-shrink-0 w-3rem h-3rem p-tag p-tag-info" aria-hidden="true">
          <i class="fa-regular fa-rotate-left text-xl"></i>
        </span>
        <div class="flex-1 min-w-0">
          <div id="kpiUndoCnt" class="text-2xl font-semibold">${undoCount}</div>
          <div class="font-medium">Undo snapshots</div>
          <div id="kpiUndoSummary" class="text-sm text-600 mt-1">${undoSubInitial}</div>
        </div>
      </section>
    </div>
  </div>
  <div class="flex flex-wrap align-items-center gap-2 text-sm text-600 mb-3" role="status">
    <span id="statusAuthorizedDevTxt">${devCount} hub device${devCount == 1 ? '' : 's'} available</span>
    <span aria-hidden="true">&middot;</span>
    <span>Default mesh pacing ${pacing} ms</span>
    <span aria-hidden="true">&middot;</span>
    <span>${autoCfgTxt}</span>
  </div>
</div>
""")
}

// ============================================================================
// CONFIG PAGE (STANDARD UI2 PRIMEVUE CARDS + AUTO DEVICE POOL PRESERVATION)
// ============================================================================

Map configPage(Map params = null) {
    debugLog("configPage opened.")
    ensureAccessToken()
    ensureInitialInstallDefaults()

    dynamicPage(name: "configPage", title: "", nextPage: "mainPage", nextText: "Done") {
        section {
            paragraph """<div class="rc-header-card native-config-hidden" style="display:none!important;">${renderConfigPageBootstrapStyles()}</div>"""
            input "devicePoolConfiguredFlag", "bool", title: "", defaultValue: true, width: 12
            DEVICE_POOL_CATALOG.each { Map cat ->
                input(
                    name: cat.input as String,
                    type: cat.cap as String,
                    title: cat.title as String,
                    multiple: true,
                    required: false,
                    hideWhenEmpty: true,
                    width: 12
                )
            }
        }

        section("Bulk Execution and Mesh Safety") {
            input name: "defaultPacingMs",
                  type: "number",
                  title: "Default Command Pacing Between Devices (0 to 500 ms)",
                  range: "0..500",
                  defaultValue: 75,
                  required: false,
                  width: 12

            input name: "autoConfigurePrefs",
                  type: "bool",
                  title: "Automatically run configure() after updating Driver Preferences (when supported by the driver)",
                  defaultValue: false,
                  width: 12
        }

        section("Security & OAuth Token") {
            paragraph stripLibraryMarkers("""
<div class="flex align-items-center justify-content-between gap-3 flex-wrap">
  <div class="text-base text-900 line-height-3 mb-0" style="flex:1 1 240px; color: var(--text-primary);">
    <span>Regenerate OAuth access token and write editor key if existing endpoints are ever compromised.</span>
  </div>
  <div>
    <button type="button" id="proxyRegenerateOAuthBtn" class="p-button p-component reliability-action-button p-button-rounded p-button-danger px-3 white-space-nowrap flex-shrink-0"><span class="p-button-icon p-button-icon-left fa-regular fa-key"></span><span class="p-button-label">Regenerate OAuth Token</span></button>
  </div>
</div>
""")
            input name: "regenerateTokenBtn", type: "button", title: "Regenerate OAuth Token", width: 12
        }

        section("Logging") {
            input name: "enableInfo",
                  type: "bool",
                  title: "Enable Info Logging (logs summary of bulk updates and undo rollbacks)",
                  defaultValue: true,
                  width: 12

            input name: "enableDebug",
                  type: "bool",
                  title: "Enable Debug Logging (automatically turns off after 30 minutes)",
                  defaultValue: false,
                  width: 12
        }
    }
}

String renderConfigPageBootstrapStyles() {
    List<Map> catalogMeta = DEVICE_POOL_CATALOG.collect { Map cat -> [input: (cat.input as String), cap: (cat.cap as String)] }
    Map bootMap = [
        appId             : (app.id ?: "").toString(),
        poolCatalog       : catalogMeta,
        defaultPacingMs   : getDefaultPacingMs(),
        autoConfigurePrefs: (settings?.autoConfigurePrefs == true),
        hasAccessToken    : Boolean.valueOf(state?.accessToken != null && state.accessToken.toString().length() > 0),
        enableInfo        : (settings?.enableInfo != false),
        enableDebug       : (settings?.enableDebug == true)
    ]
    String bootJson = safeInlineJson(bootMap)
    String mountFn = "_rcMountBulkConfig_${STATIC_BUNDLE_VERSION}"
    String cssUrl = getStaticAssetApiUrl("config_css")
    String jsUrl = getStaticAssetApiUrl("config_js")
    if (cssUrl && jsUrl) {
        return """${getSharedBootstrapHeadLinks()}<style class="rc-critical-style">${getCriticalAntiFoucCss()}</style><link rel="stylesheet" href="${cssUrl}"><script>(function(){var b=${bootJson},fn='${mountFn}',u='${jsUrl}';if(typeof window[fn]==='function'){window[fn](b);return;}var s=document.createElement('script');s.src=u;s.async=false;s.onload=function(){if(typeof window[fn]==='function')window[fn](b);};document.head.appendChild(s);})();</script>"""
    }
    return """${getSharedBootstrapHeadLinks()}<style class="rc-theme-style">${getConfigPageCssBlock()}</style><script>(function(){${getConfigPageBundleJs()}\nwindow['${mountFn}'](${bootJson});})();</script>"""
}

String getConfigPageCssBlock() {
    return getCachedStaticString("configPageCssBlock") {
        getSharedCssBlock() + "\n" + '''
.mdl-cell:empty, .mdl-card:empty { display: none !important; margin: 0 !important; padding: 0 !important; height: 0 !important; border: none !important; }
.rc-header-section-wrapper, .mdl-card:has(.rc-config-section-card), .mdl-card:has(.rc-header-card), .form-horizontal {
  background: transparent !important; border: none !important; box-shadow: none !important; padding: 0 !important; margin: 0 !important; min-height: unset !important; height: auto !important; width: 100% !important; max-width: 100% !important; display: block !important; box-sizing: border-box !important; overflow: visible !important;
}
details.rc-config-section-card, .rc-config-section-card { padding: 0 !important; margin: 0 0 1rem 0 !important; width: 100% !important; max-width: 100% !important; box-sizing: border-box !important; overflow: visible !important; display: block !important; font-size: 1rem !important; background: var(--bg-primary) !important; color: var(--text-color, var(--text-primary)) !important; }
details.rc-config-section-card > summary { padding: 1.25rem !important; font-size: 1.25rem !important; font-weight: 700 !important; color: var(--text-color, var(--text-primary)) !important; display: flex !important; align-items: center !important; justify-content: space-between !important; flex-wrap: wrap !important; gap: 0.75rem !important; cursor: pointer !important; user-select: none !important; list-style: none !important; }
details.rc-config-section-card > summary::-webkit-details-marker, details.rc-config-section-card > summary::marker { display: none !important; content: "" !important; }
details.rc-config-section-card[open] > summary { border-bottom: 1px solid var(--surface-border, var(--border-color)) !important; padding-bottom: 1rem !important; }
details.rc-config-section-card[open] > summary .hubitat-accordion-icon { transform: rotate(180deg); }
.hubitat-summary-left { display: flex; align-items: center; gap: 0.5rem; min-width: 0; }
.rc-cfg-acc-badge { max-width: 100%; white-space: normal; text-align: center; height: auto; border-radius: 0.75rem; }
.rc-cfg-accordion-body { padding: 1.25rem !important; display: flex !important; flex-direction: column !important; gap: 1.25rem !important; width: 100% !important; box-sizing: border-box !important; }
.rc-cfg-accordion-body .mdl-card__supporting-text { display: flex !important; flex-direction: column !important; gap: 1.25rem !important; width: 100% !important; box-sizing: border-box !important; }
.rc-cfg-native-heading-hidden { display: none !important; height: 0 !important; margin: 0 !important; padding: 0 !important; }
.rc-config-section-card .mdl-grid { display: flex !important; flex-direction: column !important; gap: 1.25rem !important; position: relative !important; margin: 0 !important; padding: 0 !important; width: 100% !important; max-width: 100% !important; box-sizing: border-box !important; overflow: visible !important; }
.rc-config-section-card .mdl-grid:not(:has(.mdl-cell:not(.capability):not(.native-config-hidden)):not(:has(.rc-cfg-native-heading-hidden))) { display: none !important; margin: 0 !important; padding: 0 !important; height: 0 !important; }
.rc-config-section-card .mdl-grid > .form-group:not(:has(.mdl-cell)):not(:has(input:not([type="hidden"]))) { position: absolute !important; width: 0 !important; height: 0 !important; margin: 0 !important; padding: 0 !important; overflow: hidden !important; pointer-events: none !important; }
.rc-cfg-accordion-body :is(.mdl-cell, [class*="mdl-cell--"], .col-12, .col-xs-12, .col-sm-12, .col-md-12, .col-lg-12, .field, .p-field) { margin: 0 !important; padding: 0 !important; width: 100% !important; max-width: 100% !important; flex: 0 0 auto !important; min-height: unset !important; display: block !important; box-sizing: border-box !important; overflow: visible !important; }
.rc-cfg-accordion-body .mdl-cell:has(> .rc-cfg-native-heading-hidden) { display: none !important; margin: 0 !important; }
.rc-config-section-card :is(.form-group, .mdl-textfield, .mdl-selectfield, .input-field, .he-input-wrapper, .SumoSelect) { margin: 0 !important; padding: 0 !important; width: 100% !important; max-width: 100% !important; display: block !important; position: relative !important; box-sizing: border-box !important; }
.rc-config-section-card :is(.mdl-textfield:after, .mdl-textfield:before, .mdl-selectfield:after, .mdl-selectfield:before, .mdl-textfield__label:after, .mdl-selectfield__icon, .mdl-selectfield > i, .SumoSelect > .CaptionCont, .SumoSelect > .optWrapper, .select-wrapper span.caret, .req-ind, .required-indicator) { display: none !important; content: none !important; }
.rc-config-section-card .p-dropdown.w-full { max-width: min(620px, 100%) !important; height: 2.75rem !important; min-height: 2.75rem !important; border-radius: 1.5rem !important; }
.rc-config-section-card .p-dropdown.w-full .p-dropdown-label { padding: 0 0.25rem 0 1rem !important; font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; }
.rc-config-section-card :is(.control-label, label.mdl-textfield__label, label.mdl-selectfield__label, .mdl-cell > label, .form-group > label, .mdl-textfield > label, .field > label, .p-field > label):not(.mdl-switch):not(.mdl-checkbox):not(.rc-pv-switch-label) {
  font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; font-weight: 600 !important; color: var(--text-color, var(--text-primary)) !important; margin: 0 0 0.375rem 0 !important; padding: 0 0 0 0.25rem !important; display: flex !important; align-items: center !important; position: static !important; top: auto !important; left: auto !important; transform: none !important; pointer-events: auto !important; width: 100% !important; line-height: 1.4 !important;
}
.rc-config-section-card input[type="text"], .rc-config-section-card input[type="number"] {
  font-family: var(--font-family, Roboto, Helvetica, Arial, sans-serif) !important; font-size: 1rem !important; height: 2.75rem !important; min-height: 2.75rem !important; border-radius: 1.5rem !important; padding: 0.5rem 1rem !important; border: 1px solid var(--surface-border, var(--border-color)) !important; background: var(--surface-card, var(--bg-primary)) !important; color: var(--text-color, var(--text-primary)) !important; width: 100% !important; max-width: 380px !important; box-sizing: border-box !important; -moz-appearance: textfield !important;
}
.rc-config-section-card input[type="number"]::-webkit-outer-spin-button, .rc-config-section-card input[type="number"]::-webkit-inner-spin-button { -webkit-appearance: none !important; margin: 0 !important; }
.rc-config-section-card div.flex.align-items-center.py-1 { padding: 0 !important; }
button[name*="regenerateTokenBtn"], input[name*="regenerateTokenBtn"] { display: none !important; }
'''
    }
}

String getConfigPageBundleJs() {
    return getCachedStaticString("configPageBundleJs") {
        StringBuilder b = new StringBuilder(32768)
        b.append("(function(){\n")
        b.append(getSharedJsPrelude())
        b.append("\nwindow._rcMountBulkConfig_${STATIC_BUNDLE_VERSION}=function(boot){\n")
        b.append("var BOOT=boot||{};\n")
        b.append("var poolCatalog=Array.isArray(BOOT.poolCatalog)?BOOT.poolCatalog:[];\n")
        b.append(getConfigPageJs())
        b.append("\n};\n})();")
        return b.toString()
    }
}

String getConfigPageJs() {
    return '''
  var isMutating = false;
  var syncedIdsByInput = {};
  var preloadRunning = false;
  var preloadDone = false;

  function syncInputToHubitat(inputName) {
    var ids = syncedIdsByInput[inputName];
    if (!Array.isArray(ids)) return;
    var csv = ids.join(",");
    document.querySelectorAll('input[name="settings[' + inputName + ']"]').forEach(function(h) {
      h.disabled = false;
      h.removeAttribute("disabled");
      h.value = csv;
      h.setAttribute("value", csv);
      try {
        h.dispatchEvent(new Event("input", { bubbles: true }));
        h.dispatchEvent(new Event("change", { bubbles: true }));
      } catch (e) {}
    });
    var sel = document.querySelector('select[name="settings[' + inputName + ']"], select[name="' + inputName + '"]');
    if (sel && sel.options) {
      var want = {};
      ids.forEach(function(id) { want[id] = true; });
      for (var i = 0; i < sel.options.length; i++) {
        sel.options[i].selected = Boolean(want[String(sel.options[i].value || "").trim()]);
      }
      try { sel.dispatchEvent(new Event("change", { bubbles: true })); } catch (e2) {}
    }
  }

  function autoSyncAllHubDevices() {
    if (preloadRunning || preloadDone || typeof window.fetch !== "function") return;
    preloadRunning = true;
    var idx = 0;
    function nextCat() {
      if (idx >= poolCatalog.length) {
        preloadRunning = false;
        preloadDone = true;
        return;
      }
      var cat = poolCatalog[idx++];
      fetch("/device/listJson?capability=" + encodeURIComponent(cat.cap), { credentials: "same-origin", cache: "no-store" })
        .then(function(r) {
          if (!r || !r.ok || (r.redirected && r.url && r.url.indexOf("/login") !== -1)) return [];
          var ct = (r.headers && r.headers.get) ? String(r.headers.get("content-type") || "").toLowerCase() : "";
          if (ct.indexOf("text/html") !== -1 || (ct && ct.indexOf("json") === -1)) return [];
          return r.json();
        })
        .then(function(rows) {
          var ids = [];
          if (Array.isArray(rows)) {
            rows.forEach(function(r) {
              var id = Array.isArray(r) ? String(r[0] || "").trim() : String((r && r.id) || "").trim();
              if (id) ids.push(id);
            });
          }
          ids.sort();
          syncedIdsByInput[cat.input] = ids;
          syncInputToHubitat(cat.input);
          nextCat();
        })
        .catch(function(err) {
          if (typeof console !== "undefined" && console.warn) console.warn("[Hub Bulk Updater] Config device sync failed for " + cat.cap + ":", err && err.message ? err.message : err);
          nextCat();
        });
    }
    nextCat();
  }

  function removeStaleRcBackToParent() {
    var staleBack = document.getElementById("rcBackToParentWrap");
    if (staleBack && staleBack.parentNode) staleBack.parentNode.removeChild(staleBack);
  }

  function computeBulkSafetyBadge() {
    var pIn = document.querySelector('input[name="settings[defaultPacingMs]"], input[name="defaultPacingMs"], input[id*="defaultPacingMs"]');
    var pFallback = (BOOT.defaultPacingMs !== undefined && BOOT.defaultPacingMs !== null) ? Number(BOOT.defaultPacingMs) : 75;
    var pRaw = (pIn && String(pIn.value).trim() !== "") ? Number(pIn.value) : pFallback;
    var pacingVal = isNaN(pRaw) ? 75 : Math.max(0, Math.min(500, Math.round(pRaw)));
    var acIn = document.querySelector('input[type="checkbox"][name="settings[autoConfigurePrefs]"], input[type="checkbox"][name="autoConfigurePrefs"], input[type="checkbox"][id*="autoConfigurePrefs"]');
    var autoCfg = acIn ? Boolean(acIn.checked) : Boolean(BOOT.autoConfigurePrefs);
    return "Pacing: " + pacingVal + " ms · Auto-configure: " + (autoCfg ? "On" : "Off");
  }

  function computeSecurityBadge() {
    return BOOT.hasAccessToken ? "OAuth Active" : "OAuth Off";
  }

  function computeLoggingBadge() {
    var infIn = document.querySelector('input[type="checkbox"][name="settings[enableInfo]"], input[type="checkbox"][name="enableInfo"], input[type="checkbox"][id*="enableInfo"]');
    var dbgIn = document.querySelector('input[type="checkbox"][name="settings[enableDebug]"], input[type="checkbox"][name="enableDebug"], input[type="checkbox"][id*="enableDebug"]');
    var infoOn = infIn ? Boolean(infIn.checked) : (BOOT.enableInfo !== false);
    var debugOn = dbgIn ? Boolean(dbgIn.checked) : Boolean(BOOT.enableDebug);
    return debugOn ? (infoOn ? "Info + Debug" : "Debug Only") : (infoOn ? "Info On" : "Errors/Warnings Only");
  }

  function getBadgeForConfigSection(secKey) {
    if (secKey === "bulk execution and mesh safety") return computeBulkSafetyBadge();
    if (secKey === "security & oauth token") return computeSecurityBadge();
    if (secKey === "logging") return computeLoggingBadge();
    return "";
  }

  function refreshConfigSectionBadges() {
    ["bulk execution and mesh safety", "security & oauth token", "logging"].forEach(function(secKey) {
      var badgeEl = document.querySelector('details[data-sec-key="' + secKey + '"] > summary .rc-cfg-acc-badge');
      if (badgeEl) badgeEl.textContent = getBadgeForConfigSection(secKey);
    });
  }

  function ensureBulkConfigHostBackButton() {
    var bar = document.getElementById("divAppUISettings");
    var appIdStr = String((BOOT && BOOT.appId) || "").trim();
    if (!bar || !appIdStr || document.getElementById("rcBackToParentWrap")) return;
    var pUrl = "/installedapp/configure/" + encodeURIComponent(appIdStr) + "/mainPage";
    var ttl = "Back to Hub Bulk Updater";
    var w = document.createElement("div");
    w.id = "rcBackToParentWrap";
    w.className = "p-2";
    var a = document.createElement("a");
    a.id = "rcBackToParentLink";
    a.href = pUrl;
    a.title = ttl;
    a.setAttribute("aria-label", ttl);
    a.className = "no-underline";
    a.addEventListener("click", function(ev) {
      if (ev && (ev.ctrlKey || ev.metaKey || ev.shiftKey || ev.altKey || (ev.button != null && ev.button !== 0))) return;
      if (ev) { ev.preventDefault(); ev.stopPropagation(); }
      if (window._rcBulkCfgObsCleanup) window._rcBulkCfgObsCleanup();
      window.location.href = pUrl;
    });
    var ic = document.createElement("i");
    ic.className = "fa-regular fa-arrow-left text-2xl";
    a.appendChild(ic);
    w.appendChild(a);
    var tEl = document.getElementById("divAppUIAppTitle");
    if (tEl && tEl.parentElement === bar) bar.insertBefore(w, tEl.nextSibling);
    else {
      var fIc = bar.querySelector('a[href*="/installedapp/status/"], #divExpandAppUI, a[href*="/logs"]');
      var rW = fIc ? (fIc.parentElement === bar ? fIc : fIc.parentElement) : bar.firstChild;
      bar.insertBefore(w, rW);
    }
  }

  function applyConfigLayout() {
    if (isMutating) return;
    isMutating = true;
    try {
      ensureBulkConfigHostBackButton();
      var headerCard = document.querySelector(".rc-header-card");
      if (headerCard) {
        var hdrCell = headerCard.closest(".mdl-cell");
        if (hdrCell) hdrCell.style.setProperty("display", "none", "important");
        var pCard = headerCard.closest(".mdl-card");
        if (pCard) pCard.classList.add("rc-header-section-wrapper");
      }
      var cfgFlagIn = document.querySelector('input[name="settings[devicePoolConfiguredFlag]"], input[id*="devicePoolConfiguredFlag"]');
      if (cfgFlagIn) {
        var flagCell = cfgFlagIn.closest(".mdl-cell") || cfgFlagIn.parentElement;
        if (flagCell && !flagCell.classList.contains("rc-config-section-card")) {
          flagCell.classList.add("native-config-hidden");
          flagCell.style.setProperty("display", "none", "important");
        }
      }

      var SECTION_TITLES = {
        "bulk execution and mesh safety": true,
        "security & oauth token": true,
        "logging": true
      };
      var isFooter = function(node) {
        if (!node) return false;
        return node.id === "Done" || node.id === "removeApp" || Boolean(node.querySelector && node.querySelector('#Done, #removeApp, button[name*="_action"], input[name*="_action"]'));
      };

      var headings = [];
      document.querySelectorAll("h2, h3, h4, h5, legend, .section-title, .mdl-card__title-text, .collapse-title").forEach(function(h) {
        if (h.closest(".rc-header-card, .capability")) return;
        var txt = String(h.textContent || "").replace(/\\s+/g, " ").trim().toLowerCase();
        if (SECTION_TITLES[txt] && headings.indexOf(h) === -1) headings.push(h);
      });

      headings.forEach(function(h) {
        if (h.closest(".rc-config-section-card")) return;
        var rawTitle = String(h.textContent || "").replace(/\\s+/g, " ").trim();
        var secKey = rawTitle.toLowerCase();
        var cur = h.parentElement;
        var topEl = h;
        while (cur && cur !== document.body && cur.tagName !== "FORM" && cur.tagName !== "MAIN") {
          if (cur.querySelector(".rc-header-card") || isFooter(cur)) break;
          var cnt = headings.filter(function(x) { return cur.contains(x); }).length;
          if (cnt > 1) break;
          topEl = cur;
          cur = cur.parentElement;
        }
        if (topEl && topEl.parentElement) {
          var det = document.createElement("details");
          det.className = "rc-config-section-card p-card p-component border-1 surface-border border-round-lg shadow-none mb-3 hubitat-accordion";
          det.setAttribute("data-sec-key", secKey);

          var sumEl = document.createElement("summary");
          var badgeTxt = getBadgeForConfigSection(secKey);
          var badgeHtml = badgeTxt ? ('<span class="rc-meta-pill rc-cfg-acc-badge">' + escapeHtml(badgeTxt) + '</span>') : "";
          sumEl.innerHTML = '<div class="hubitat-summary-left flex align-items-center"><span>' + escapeHtml(rawTitle) + '</span></div>' +
            '<div class="hubitat-summary-right">' + badgeHtml + '<span class="hubitat-accordion-icon"><i class="fa-regular fa-chevron-down"></i></span></div>';

          var bodyWrap = document.createElement("div");
          bodyWrap.className = "rc-accordion-body rc-cfg-accordion-body";

          det.appendChild(sumEl);
          det.appendChild(bodyWrap);
          topEl.parentElement.insertBefore(det, topEl);

          h.classList.add("rc-cfg-native-heading-hidden");
          var nx = topEl;
          while (nx) {
            var after = nx.nextElementSibling;
            if (nx !== topEl) {
              if (nx.classList && nx.classList.contains("rc-config-section-card")) break;
              var hitsOther = headings.some(function(sh) { return sh !== h && (nx === sh || nx.contains(sh)); });
              if (hitsOther || isFooter(nx)) break;
            }
            bodyWrap.appendChild(nx);
            nx = after;
          }
        }
      });

      if (window.initHubitatPrimeSwitches) window.initHubitatPrimeSwitches(document);
      if (window.initHubitatPrimeDropdowns) window.initHubitatPrimeDropdowns(document);

      ["defaultPacingMs", "autoConfigurePrefs", "enableInfo", "enableDebug"].forEach(function(nm) {
        document.querySelectorAll('[name="settings[' + nm + ']"], [name="' + nm + '"], [id*="' + nm + '"]').forEach(function(ctrl) {
          if (ctrl._rcCfgBadgeBound) return;
          ctrl._rcCfgBadgeBound = true;
          ctrl.addEventListener("input", refreshConfigSectionBadges);
          ctrl.addEventListener("change", refreshConfigSectionBadges);
          ctrl.addEventListener("click", function() { setTimeout(refreshConfigSectionBadges, 10); });
        });
      });
      refreshConfigSectionBadges();

      var nativeRegen = null;
      document.querySelectorAll('.rc-config-section-card button, .rc-config-section-card input[type="button"], .rc-config-section-card input[type="submit"]').forEach(function(b) {
        if (b.id === "proxyRegenerateOAuthBtn" || b.closest(".capability")) return;
        var t = ((b.getAttribute("name") || "") + " " + (b.value || "") + " " + (b.textContent || "")).toLowerCase();
        if (t.indexOf("regeneratetokenbtn") !== -1 || t.indexOf("regenerate oauth token") !== -1) {
          nativeRegen = b;
          var cell = b.closest(".mdl-cell");
          if (cell && !cell.querySelector("#proxyRegenerateOAuthBtn")) {
            cell.classList.add("native-config-hidden");
            cell.style.setProperty("display", "none", "important");
            var grid = cell.closest(".mdl-grid");
            if (grid && !grid.querySelector("#proxyRegenerateOAuthBtn")) {
              grid.classList.add("native-config-hidden");
              grid.style.setProperty("display", "none", "important");
            }
          } else {
            b.classList.add("native-config-hidden");
            b.style.setProperty("display", "none", "important");
          }
        }
      });
      window._rcCfgNativeRegenBtn = nativeRegen;

      var regenProxy = document.getElementById("proxyRegenerateOAuthBtn");
      if (regenProxy && !regenProxy._rcBound) {
        regenProxy._rcBound = true;
        regenProxy.addEventListener("click", function(ev) {
          ev.preventDefault();
          ev.stopPropagation();
          var targetNative = window._rcCfgNativeRegenBtn || nativeRegen;
          if (!targetNative) return;
          var m = document.getElementById("rcCfgRegenModal");
          if (!m) {
            m = document.createElement("div");
            m.id = "rcCfgRegenModal";
            m.className = "p-dialog-mask p-component-overlay p-component-overlay-enter rc-modal-overlay";
            m.innerHTML = '<div class="p-dialog p-component p-confirm-dialog hubitat-confirm-dialog" role="alertdialog" aria-modal="true" style="display:flex;flex-direction:column;pointer-events:auto;"><div class="p-dialog-header"><span class="p-dialog-title">Regenerate OAuth Token</span><div class="p-dialog-header-icons"><button id="rcCfgRegenClose" class="p-dialog-header-icon p-dialog-header-close p-link" aria-label="Close" type="button"><i class="fa-regular fa-xmark"></i></button></div></div><div class="p-dialog-content"><span class="fa-regular fa-triangle-exclamation p-confirm-dialog-icon"></span><span class="p-confirm-dialog-message">This immediately rotates the OAuth access token and write editor key for Hub Bulk Updater. Continue?</span></div><div class="p-dialog-footer"><button id="rcCfgRegenNo" class="p-button p-component p-confirm-dialog-reject p-button-primary" type="button"><span class="p-button-label">Cancel</span></button><button id="rcCfgRegenYes" class="p-button p-component p-confirm-dialog-accept p-button-text" type="button"><span class="p-button-label">Regenerate</span></button></div></div>';
            document.body.appendChild(m);
            var cls = function() { m.classList.remove("rc-modal-open"); m.style.display = "none"; };
            document.getElementById("rcCfgRegenClose").addEventListener("click", function(e2) { e2.preventDefault(); cls(); });
            document.getElementById("rcCfgRegenNo").addEventListener("click", function(e2) { e2.preventDefault(); cls(); });
            document.getElementById("rcCfgRegenYes").addEventListener("click", function(e2) { e2.preventDefault(); cls(); targetNative.click(); });
            m.addEventListener("click", function(e2) { if (e2.target === m) { e2.preventDefault(); e2.stopPropagation(); cls(); } });
          }
          m.style.display = "flex";
          m.classList.add("rc-modal-open");
        });
      }
    } finally {
      isMutating = false;
    }
  }

  function closeCfgRegenModal() {
    var m = document.getElementById("rcCfgRegenModal");
    if (m) { m.classList.remove("rc-modal-open"); m.style.display = "none"; }
  }

  function onCfgKeydown(ev) {
    if (!document.querySelector(".rc-header-card")) {
      if (window._rcBulkCfgObsCleanup) window._rcBulkCfgObsCleanup();
      return;
    }
    if (ev.key === "Escape") closeCfgRegenModal();
  }

  function initCfg() {
    removeStaleRcBackToParent();
    var staleModal = document.getElementById("rcCfgRegenModal");
    if (staleModal && staleModal.parentNode) staleModal.parentNode.removeChild(staleModal);
    if (window._rcBulkCfgObsCleanup) window._rcBulkCfgObsCleanup();
    var cfgObs = new MutationObserver(function() {
      if (!document.querySelector(".rc-header-card")) {
        if (window._rcBulkCfgObsCleanup) window._rcBulkCfgObsCleanup();
      }
    });
    if (document.body) cfgObs.observe(document.body, { childList: true, subtree: true });
    document.addEventListener("keydown", onCfgKeydown);
    window._rcBulkCfgObsCleanup = function() {
      try { cfgObs.disconnect(); } catch (eO) {}
      removeStaleRcBackToParent();
      document.removeEventListener("keydown", onCfgKeydown);
      var oldM = document.getElementById("rcCfgRegenModal");
      if (oldM && oldM.parentNode) oldM.parentNode.removeChild(oldM);
      if (window.hideRcHelpPortal) window.hideRcHelpPortal();
      Array.prototype.slice.call(document.querySelectorAll("body > .p-dropdown-panel")).forEach(function(p) {
        if (!p._pvOwnerSelect || !document.body.contains(p._pvOwnerSelect)) {
          if (p.parentNode) p.parentNode.removeChild(p);
        }
      });
      window._rcBulkCfgObsCleanup = null;
    };
    applyConfigLayout();
    autoSyncAllHubDevices();
    setTimeout(applyConfigLayout, 180);
  }
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", initCfg);
  else initCfg();
'''
}
