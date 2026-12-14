package com.example.data.privacy

object StealthScripts {

    val COSMETIC_AD_SHIELD_JS: String = """
        (function() {
          try {
            if (!document.getElementById('__bs_ad_shield_css')) {
              var style = document.createElement('style');
              style.id = '__bs_ad_shield_css';
              style.textContent = [
                'ins.adsbygoogle,',
                '[id^="google_ads_"],',
                '[id^="div-gpt-ad"],',
                '[data-ad-slot],',
                '[data-google-query-id],',
                'iframe[src*="doubleclick.net"],',
                'iframe[src*="googlesyndication.com"],',
                'iframe[src*="taboola.com"],',
                'iframe[src*="outbrain.com"],',
                '.adsbygoogle,',
                '.ad-banner,',
                '.ad-container,',
                '.ad-slot,',
                '.sponsored-ad,',
                '.taboola-container,',
                '.outbrain-widget {',
                '  display: none !important;',
                '  visibility: hidden !important;',
                '  height: 0 !important;',
                '  min-height: 0 !important;',
                '  pointer-events: none !important;',
                '}'
              ].join('\n');
              (document.head || document.documentElement).appendChild(style);
            }
            if (!window.__bsPopupGuard) {
              window.__bsPopupGuard = true;
              var origOpen = window.open;
              window.open = function(url, name, specs) {
                if (!url || /doubleclick|popads|popcash|propellerads|adsterra|exoclick/i.test(String(url))) {
                  return null;
                }
                return origOpen ? origOpen.apply(window, arguments) : null;
              };
            }
          } catch (e) {}
        })();
    """.trimIndent()

    val STEALTH_PRIVACY_JS: String = """
        (function() {
          try {
            if (window.__bsStealthApplied) return;
            window.__bsStealthApplied = true;

            try { Object.defineProperty(navigator, 'webdriver', { get: function() { return undefined; } }); } catch(e) {}
            try { Object.defineProperty(navigator, 'doNotTrack', { get: function() { return '1'; } }); } catch(e) {}
            try { Object.defineProperty(navigator, 'globalPrivacyControl', { get: function() { return true; } }); } catch(e) {}
            try { Object.defineProperty(navigator, 'hardwareConcurrency', { get: function() { return 4; } }); } catch(e) {}
            try { Object.defineProperty(navigator, 'deviceMemory', { get: function() { return 4; } }); } catch(e) {}
            try {
              if (navigator.getBattery) {
                navigator.getBattery = function() { return Promise.reject(new Error('Privacy protected')); };
              }
            } catch(e) {}
            try {
              if (navigator.sendBeacon) {
                navigator.sendBeacon = function() { return true; };
              }
            } catch(e) {}
            try {
              var blockedRtc = function() {
                throw new DOMException('WebRTC disabled by BitShield Stealth Mode', 'SecurityError');
              };
              if (window.RTCPeerConnection) { window.RTCPeerConnection = blockedRtc; }
              if (window.webkitRTCPeerConnection) { window.webkitRTCPeerConnection = blockedRtc; }
              if (window.mozRTCPeerConnection) { window.mozRTCPeerConnection = blockedRtc; }
              if (navigator.mediaDevices && navigator.mediaDevices.enumerateDevices) {
                navigator.mediaDevices.enumerateDevices = function() { return Promise.resolve([]); };
              }
            } catch(e) {}
            try {
              var origToDataURL = HTMLCanvasElement.prototype.toDataURL;
              HTMLCanvasElement.prototype.toDataURL = function() {
                try {
                  var ctx = this.getContext('2d');
                  if (ctx && this.width > 0 && this.height > 0) {
                    var px = ctx.getImageData(0, 0, 1, 1);
                    px.data[0] = (px.data[0] ^ 1);
                    ctx.putImageData(px, 0, 0);
                  }
                } catch(inner) {}
                return origToDataURL.apply(this, arguments);
              };
            } catch(e) {}
          } catch (e) {}
        })();
    """.trimIndent()
}
