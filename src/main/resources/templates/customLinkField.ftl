<div class="form-cell customlink-cell" ${elementMetaData!}>
    <#if !(element.properties.hideLabel! == "true")>
    <label field-tooltip="${elementParamName!}" class="label">${element.properties.label!} <span class="form-cell-validator">${decoration!}</span><#if error??> <span class="form-error-message">${error}</span></#if></label>
    </#if>
    <div class="form-cell-value customlink-wrap" id="${elementParamName!}_clwrap">${linkHtml!}</div>
    <#if element.properties.description?has_content>
        <div class="customlink-desc" style="font-size:12px;color:#888;margin-top:2px;">${element.properties.description!?html}</div>
    </#if>
    <#if linkStore>
        <input type="hidden" id="${elementParamName!}" name="${elementParamName!}" value="${linkUrl!?html}" />
    </#if>
    <#if linkWatch?has_content>
    <script type="text/javascript">
    (function(){
        var cfg = {
            url: "${linkUrlTemplate?js_string}",
            text: "${linkTextTemplate?js_string}",
            tip: "${linkTooltipTemplate?js_string}",
            params: [<#list linkParams as p>["${p[0]?js_string}","${p[1]?js_string}"]<#if p?has_next>,</#if></#list>],
            watch: {<#list linkWatch?keys as k>"${k?js_string}":"${linkWatch[k]?js_string}"<#if k?has_next>,</#if></#list>},
            target: "${linkTarget?js_string}",
            cls: "${linkClasses?js_string}",
            icon: "${linkIcon?js_string}",
            inline: "${linkInline?js_string}",
            ext: ${(element.properties.externalIcon! == "true")?c},
            hide: ${(element.properties.hideWhenEmpty! == "true")?c},
            skip: ${(element.properties.skipEmptyParams! == "true")?c}
        };
        var p = "${elementParamName!?js_string}";
        var names = Object.keys(cfg.watch).map(function(k){ return cfg.watch[k]; });
        var SAFE = ["http","https","mailto","tel","sms","ftp","ftps","sftp"];
        function enc(v){ return encodeURIComponent(v); }
        function val(name){
            var els = document.getElementsByName(name), out = [];
            for (var i = 0; i < els.length; i++) {
                var e = els[i];
                if ((e.type === "checkbox" || e.type === "radio") && !e.checked) continue;
                if (e.tagName === "SELECT" && e.multiple) {
                    for (var j = 0; j < e.options.length; j++) if (e.options[j].selected) out.push(e.options[j].value);
                } else { out.push(e.value); }
            }
            return out.join(";");
        }
        function fill(t, urlMode){
            return (t || "").replace(/\{(!?)([A-Za-z0-9_\-.]+)\}/g, function(m, raw, id){
                var v = cfg.watch[id] ? val(cfg.watch[id]) : "";
                return urlMode && !raw ? enc(v) : v;
            });
        }
        function safe(u){
            var s = u.replace(/[\x00-\x20\x7F]/g, "");
            if (!s) return false;
            var m = /^([A-Za-z][A-Za-z0-9+.\-]*):/.exec(s);
            if (m) return SAFE.indexOf(m[1].toLowerCase()) >= 0;
            var c = s.indexOf(":");
            if (c < 0) return true;
            var cut = s.search(/[\/?#]/);
            return cut >= 0 && cut < c;
        }
        function build(){
            var url = fill(cfg.url, true).trim(), q = [];
            for (var i = 0; i < cfg.params.length; i++) {
                var n = (cfg.params[i][0] || "").trim(), v = fill(cfg.params[i][1], false);
                if (!n || (cfg.skip && !v)) continue;
                q.push(enc(n) + "=" + enc(v));
            }
            if (q.length) {
                var frag = "", h = url.indexOf("#");
                if (h >= 0) { frag = url.substring(h); url = url.substring(0, h); }
                var sep = url.indexOf("?") >= 0 ? (/[?&]$/.test(url) ? "" : "&") : "?";
                url = url + sep + q.join("&") + frag;
            }
            return url;
        }
        function refresh(){
            var wrap = document.getElementById(p + "_clwrap"), hid = document.getElementById(p);
            var url = build(), text = fill(cfg.text, false).trim(), tip = fill(cfg.tip, false).trim();
            var ok = url && safe(url);
            if (hid) hid.value = ok ? url : "";
            while (wrap.firstChild) wrap.removeChild(wrap.firstChild);
            if (!ok) { if (!cfg.hide) wrap.appendChild(document.createTextNode(text)); return; }
            var a = document.createElement("a");
            a.setAttribute("href", url);
            a.className = cfg.cls;
            if (cfg.inline) a.style.cssText = cfg.inline;
            if (cfg.target !== "_self") a.setAttribute("target", cfg.target);
            if (cfg.target === "_blank") a.setAttribute("rel", "noopener noreferrer");
            if (tip) a.setAttribute("title", tip);
            if (cfg.icon) { var i = document.createElement("i"); i.className = cfg.icon; i.setAttribute("aria-hidden", "true"); a.appendChild(i); a.appendChild(document.createTextNode(" ")); }
            a.appendChild(document.createTextNode(text || url));
            if (cfg.ext && cfg.target === "_blank") {
                var x = document.createElement("i"); x.className = "fas fa-external-link-alt cl-ext"; x.setAttribute("aria-hidden", "true");
                x.style.fontSize = ".75em"; x.style.opacity = ".7";
                a.appendChild(document.createTextNode(" ")); a.appendChild(x);
            }
            wrap.appendChild(a);
        }
        var timer = null;
        function schedule(e){ if (e.target && e.target.name && names.indexOf(e.target.name) >= 0) { clearTimeout(timer); timer = setTimeout(refresh, 250); } }
        document.addEventListener("input", schedule, true);
        document.addEventListener("change", schedule, true);
    })();
    </script>
    </#if>
</div>
