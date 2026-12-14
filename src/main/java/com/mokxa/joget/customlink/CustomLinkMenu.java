package com.mokxa.joget.customlink;

import org.joget.apps.app.service.AppPluginUtil;
import org.joget.apps.app.service.AppUtil;
import org.joget.apps.userview.model.UserviewMenu;
import org.joget.commons.util.StringUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Userview menu with two modes.
 * <ul>
 *   <li><b>Single link</b>: the menu item itself goes to a dynamic URL, in the same window, a new window or embedded in
 *   the page.</li>
 *   <li><b>Link hub</b>: the menu opens a page of link cards, each with its own URL, icon, description and target.</li>
 * </ul>
 * URLs and parameter values accept hash variables (#currentUser.username#, #requestParam.id#, #envVariable.x#, ...)
 * and {name} tokens, which take the value of request parameter "name".
 */
public class CustomLinkMenu extends UserviewMenu {

    @Override
    public String getName() {
        return "Custom Link Menu";
    }

    @Override
    public String getVersion() {
        return Activator.VERSION;
    }

    @Override
    public String getDescription() {
        return AppPluginUtil.getMessage("customlink.menu.desc", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getLabel() {
        return AppPluginUtil.getMessage("customlink.menu.label", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getClassName() {
        return getClass().getName();
    }

    @Override
    public String getPropertyOptions() {
        return AppUtil.readPluginResource(getClassName(), "/properties/CustomLinkMenu.json", null, true, Activator.MESSAGES);
    }

    @Override
    public String getCategory() {
        return "Custom";
    }

    @Override
    public String getIcon() {
        return "<i class=\"fas fa-link\"></i>";
    }

    private boolean isHub() {
        return "hub".equals(getPropertyString("mode"));
    }

    /** True when the menu item is a plain link (no page of its own). */
    private boolean isDirectLink() {
        if (isHub()) {
            return false;
        }
        String t = getPropertyString("target");
        return !"iframe".equals(t);
    }

    @Override
    public boolean isHomePageSupported() {
        return !isDirectLink();
    }

    // ------------------------------------------------------------------ URL building

    private Function<String, String> requestResolver() {
        return name -> {
            String v = getRequestParameterString(name);
            return v == null ? "" : v;
        };
    }

    String buildUrl(String urlTemplate, Object paramGrid) {
        Function<String, String> resolver = requestResolver();
        String url = LinkUtil.fillUrl(Hash.url(urlTemplate), resolver).trim();
        List<String[]> params = new ArrayList<>();
        for (String[] p : LinkUtil.gridPairs(paramGrid, "name", "value")) {
            params.add(new String[]{p[0], LinkUtil.fillText(Hash.text(p[1]), resolver)});
        }
        return LinkUtil.appendParams(url, params, "true".equals(getPropertyString("skipEmptyParams")));
    }

    private String menuLabel() {
        String label = getPropertyString("label");
        return label == null ? "" : StringUtil.stripHtmlRelaxed(label);
    }

    private String directAnchor(String attr, String id, String cssClass, String extra) {
        String url = buildUrl(getPropertyString("url"), getProperty("parameters"));
        if (!LinkUtil.isSafeUrl(url)) {
            url = "#";
        }
        String target = LinkUtil.target(getPropertyString("target"));
        StringBuilder a = new StringBuilder("<a");
        if (attr != null && !attr.isEmpty()) {
            a.append(' ').append(attr);
        }
        if (id != null && !id.isEmpty()) {
            a.append(" id=\"").append(LinkUtil.html(id)).append('"');
        }
        a.append(" class=\"").append(LinkUtil.html(cssClass)).append("\" href=\"").append(LinkUtil.html(url)).append('"');
        if (!"_self".equals(target)) {
            a.append(" target=\"").append(target).append('"');
        }
        if ("_blank".equals(target)) {
            a.append(" rel=\"noopener noreferrer\"");
        }
        a.append("><span>").append(menuLabel());
        if (extra != null) {
            a.append(extra);
        }
        a.append("</span></a>");
        return a.toString();
    }

    // ------------------------------------------------------------------ menu rendering

    @Override
    public String getDecoratedMenu() {
        if (!isDirectLink()) {
            return null;
        }
        return directAnchor(null, null, "menu-link default", null);
    }

    @Override
    public String render(String id, String cssClass, String style, String attr, boolean isBuilder) {
        String type = getPropertyString("type");
        if (type == null || type.isEmpty() || !isDirectLink()) {
            return super.render(id, cssClass, style, attr, isBuilder);
        }
        return directAnchor(attr, id, cssClass, style);
    }

    @Override
    public String getRenderPage() {
        if (isHub()) {
            return renderHub();
        }
        String url = buildUrl(getPropertyString("url"), getProperty("parameters"));
        if (!LinkUtil.isSafeUrl(url)) {
            return "<div class=\"alert alert-warning\">" + LinkUtil.html(
                    AppPluginUtil.getMessage("customlink.menu.invalidUrl", getClassName(), Activator.MESSAGES)) + "</div>";
        }
        int height = parse(getPropertyString("iframeHeight"), 600);
        return "<iframe class=\"cl-frame\" src=\"" + LinkUtil.html(url) + "\" title=\"" + LinkUtil.html(menuLabelText())
                + "\" style=\"width:100%;min-height:" + height + "px;border:0;\" loading=\"lazy\""
                + " referrerpolicy=\"strict-origin-when-cross-origin\"></iframe>";
    }

    private String menuLabelText() {
        String l = getPropertyString("label");
        return l == null ? "" : l.replaceAll("<[^>]*>", "").trim();
    }

    private String renderHub() {
        int columns = Math.max(1, Math.min(parse(getPropertyString("columns"), 3), 6));
        boolean list = "list".equals(getPropertyString("layout"));
        boolean newWindowIcon = "true".equals(getPropertyString("externalIcon"));
        Function<String, String> resolver = requestResolver();

        StringBuilder html = new StringBuilder();
        html.append("<style>")
            .append(".cl-hub{padding:4px 0}")
            .append(".cl-hub h2.cl-hub-title{font-size:1.4rem;margin:0 0 4px}")
            .append(".cl-hub .cl-hub-intro{color:#6b7280;margin:0 0 18px}")
            .append(".cl-hub .cl-grid{display:grid;gap:16px;grid-template-columns:repeat(").append(columns).append(",minmax(0,1fr))}")
            .append("@media (max-width:900px){.cl-hub .cl-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}")
            .append("@media (max-width:560px){.cl-hub .cl-grid{grid-template-columns:1fr}}")
            .append(".cl-hub .cl-grid.cl-list{grid-template-columns:1fr;gap:8px}")
            .append(".cl-hub a.cl-card{display:flex;gap:14px;align-items:flex-start;padding:16px 18px;background:#fff;")
            .append("border:1px solid rgba(0,0,0,.08);border-radius:10px;color:inherit;text-decoration:none;")
            .append("transition:box-shadow .15s,transform .15s,border-color .15s}")
            .append(".cl-hub a.cl-card:hover,.cl-hub a.cl-card:focus{box-shadow:0 6px 18px rgba(0,0,0,.08);")
            .append("transform:translateY(-1px);border-color:var(--theme-primary,#1677ff);text-decoration:none}")
            .append(".cl-hub .cl-ico{flex:0 0 40px;height:40px;border-radius:8px;display:flex;align-items:center;")
            .append("justify-content:center;font-size:18px;color:#fff;background:var(--theme-primary,#1677ff)}")
            .append(".cl-hub .cl-body{min-width:0}")
            .append(".cl-hub .cl-name{font-weight:600;display:block;margin-bottom:2px}")
            .append(".cl-hub .cl-desc{color:#6b7280;font-size:.875rem;display:block}")
            .append(".cl-hub .cl-ext{font-size:.7em;opacity:.6;margin-left:4px}")
            .append(".cl-hub .cl-empty{color:#6b7280}")
            .append("</style>");
        html.append("<div class=\"cl-hub\">");

        String title = getPropertyString("pageTitle");
        if (title != null && !title.trim().isEmpty()) {
            html.append("<h2 class=\"cl-hub-title\">").append(LinkUtil.html(Hash.text(title))).append("</h2>");
        }
        String intro = getPropertyString("intro");
        if (intro != null && !intro.trim().isEmpty()) {
            html.append("<p class=\"cl-hub-intro\">").append(LinkUtil.html(Hash.text(intro))).append("</p>");
        }

        html.append("<div class=\"cl-grid").append(list ? " cl-list" : "").append("\">");
        int shown = 0;
        for (Map<String, Object> row : LinkUtil.gridRows(getProperty("links"))) {
            String url = LinkUtil.fillUrl(Hash.url(LinkUtil.str(row.get("url"))), resolver).trim();
            String label = LinkUtil.fillText(Hash.text(LinkUtil.str(row.get("label"))), resolver).trim();
            if (url.isEmpty() || !LinkUtil.isSafeUrl(url)) {
                continue;
            }
            if (label.isEmpty()) {
                label = url;
            }
            String desc = LinkUtil.fillText(Hash.text(LinkUtil.str(row.get("description"))), resolver).trim();
            String icon = LinkUtil.cssClasses(LinkUtil.str(row.get("icon")));
            if (icon.isEmpty()) {
                icon = "fas fa-link";
            }
            String t = LinkUtil.str(row.get("target"));
            if (t.isEmpty()) {
                t = LinkUtil.isExternal(url) ? "blank" : "self";
            }
            String target = LinkUtil.target(t);

            html.append("<a class=\"cl-card\" href=\"").append(LinkUtil.html(url)).append('"');
            if (!"_self".equals(target)) {
                html.append(" target=\"").append(target).append('"');
            }
            if ("_blank".equals(target)) {
                html.append(" rel=\"noopener noreferrer\"");
            }
            html.append("><span class=\"cl-ico\"><i class=\"").append(icon).append("\" aria-hidden=\"true\"></i></span>")
                .append("<span class=\"cl-body\"><span class=\"cl-name\">").append(LinkUtil.html(label));
            if (newWindowIcon && "_blank".equals(target)) {
                html.append("<i class=\"fas fa-external-link-alt cl-ext\" aria-hidden=\"true\"></i>");
            }
            html.append("</span>");
            if (!desc.isEmpty()) {
                html.append("<span class=\"cl-desc\">").append(LinkUtil.html(desc)).append("</span>");
            }
            html.append("</span></a>");
            shown++;
        }
        html.append("</div>");
        if (shown == 0) {
            html.append("<p class=\"cl-empty\">").append(LinkUtil.html(
                    AppPluginUtil.getMessage("customlink.menu.noLinks", getClassName(), Activator.MESSAGES))).append("</p>");
        }
        html.append("</div>");
        return html.toString();
    }

    private static int parse(String s, int dflt) {
        try {
            return (s == null || s.trim().isEmpty()) ? dflt : Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return dflt;
        }
    }
}
