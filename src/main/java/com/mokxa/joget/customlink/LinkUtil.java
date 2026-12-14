package com.mokxa.joget.customlink;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure link-building helpers (no Joget classes, so they are unit-testable).
 *
 * Templates use {name} tokens. In a URL the token value is URL-encoded unless the token is written {!name}, which
 * inserts the raw value (for a value that is itself a path or a full URL). In link text every token is inserted raw and
 * the caller escapes the result for HTML.
 */
public final class LinkUtil {

    /** Schemes a link may use. Anything else (javascript:, data:, vbscript:, file:, ...) is refused. */
    public static final Set<String> SAFE_SCHEMES = Collections.unmodifiableSet(new LinkedHashSet<>(
            Arrays.asList("http", "https", "mailto", "tel", "sms", "ftp", "ftps", "sftp")));

    private static final Pattern TOKEN = Pattern.compile("\\{(!?)([A-Za-z0-9_\\-.]+)\\}");
    private static final Pattern SCHEME = Pattern.compile("^([A-Za-z][A-Za-z0-9+.\\-]*):");
    private static final Pattern CONTROL = Pattern.compile("[\\x00-\\x20\\x7F]");
    private static final Pattern CSS_CLASSES = Pattern.compile("^[A-Za-z0-9_\\- ]*$");

    private LinkUtil() {
    }

    // ------------------------------------------------------------------ templates

    /** Replaces {name} tokens; values are URL-encoded except for {!name}. Unknown tokens become empty. */
    public static String fillUrl(String template, Function<String, String> resolver) {
        return fill(template, resolver, true);
    }

    /** Replaces {name} and {!name} tokens with raw values (for link text and labels). */
    public static String fillText(String template, Function<String, String> resolver) {
        return fill(template, resolver, false);
    }

    private static String fill(String template, Function<String, String> resolver, boolean urlMode) {
        if (template == null) {
            return "";
        }
        Matcher m = TOKEN.matcher(template);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String v = resolver.apply(m.group(2));
            v = v == null ? "" : v;
            if (urlMode && m.group(1).isEmpty()) {
                v = encode(v);
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(v));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** Token names a template refers to, in order, without duplicates. */
    public static List<String> tokens(String template) {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        if (template != null) {
            Matcher m = TOKEN.matcher(template);
            while (m.find()) {
                ids.add(m.group(2));
            }
        }
        return new ArrayList<>(ids);
    }

    /** URL-encodes a query value (spaces become %20, not +). */
    public static String encode(String v) {
        return v == null ? "" : URLEncoder.encode(v, StandardCharsets.UTF_8).replace("+", "%20");
    }

    // ------------------------------------------------------------------ query parameters

    /**
     * Appends name=value pairs to the URL before any #fragment. Pairs with an empty name are skipped; pairs whose
     * value is empty are skipped when skipEmpty is true. Names and values are URL-encoded.
     */
    public static String appendParams(String url, List<String[]> params, boolean skipEmpty) {
        if (url == null) {
            url = "";
        }
        if (params == null || params.isEmpty()) {
            return url;
        }
        StringBuilder query = new StringBuilder();
        for (String[] p : params) {
            String name = p.length > 0 && p[0] != null ? p[0].trim() : "";
            String value = p.length > 1 && p[1] != null ? p[1] : "";
            if (name.isEmpty() || (skipEmpty && value.isEmpty())) {
                continue;
            }
            if (query.length() > 0) {
                query.append('&');
            }
            query.append(encode(name)).append('=').append(encode(value));
        }
        if (query.length() == 0) {
            return url;
        }
        String fragment = "";
        int hash = url.indexOf('#');
        if (hash >= 0) {
            fragment = url.substring(hash);
            url = url.substring(0, hash);
        }
        String sep = url.contains("?") ? (url.endsWith("?") || url.endsWith("&") ? "" : "&") : "?";
        return url + sep + query + fragment;
    }

    /** Reads a Joget grid property (Object[] of Map) into [name, value] pairs. */
    public static List<String[]> gridPairs(Object grid, String nameKey, String valueKey) {
        List<String[]> out = new ArrayList<>();
        if (grid instanceof Object[]) {
            for (Object o : (Object[]) grid) {
                if (o instanceof Map) {
                    Map<?, ?> row = (Map<?, ?>) o;
                    out.add(new String[]{str(row.get(nameKey)), str(row.get(valueKey))});
                }
            }
        }
        return out;
    }

    /** Reads a Joget grid property (Object[] of Map) into a list of maps. */
    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> gridRows(Object grid) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (grid instanceof Object[]) {
            for (Object o : (Object[]) grid) {
                if (o instanceof Map) {
                    out.add((Map<String, Object>) o);
                }
            }
        }
        return out;
    }

    public static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    // ------------------------------------------------------------------ safety

    /**
     * True when the URL may be put in an href: a relative URL, a protocol-relative //host URL, or an absolute URL whose
     * scheme is in {@link #SAFE_SCHEMES}. Browsers ignore tabs, new lines and other control characters inside a scheme,
     * so those are removed before the scheme is checked.
     */
    public static boolean isSafeUrl(String url) {
        if (url == null) {
            return false;
        }
        String u = CONTROL.matcher(url).replaceAll("");
        if (u.isEmpty()) {
            return false;
        }
        Matcher m = SCHEME.matcher(u);
        if (m.find()) {
            return SAFE_SCHEMES.contains(m.group(1).toLowerCase(Locale.ROOT));
        }
        // No scheme. A colon before the first / ? or # would still be read as a scheme by some parsers.
        int colon = u.indexOf(':');
        if (colon >= 0) {
            int cut = firstIndexOf(u, '/', '?', '#');
            return cut >= 0 && cut < colon;
        }
        return true;
    }

    private static int firstIndexOf(String s, char... chars) {
        int best = -1;
        for (char c : chars) {
            int i = s.indexOf(c);
            if (i >= 0 && (best < 0 || i < best)) {
                best = i;
            }
        }
        return best;
    }

    /** True when the URL leaves the current site (absolute http(s) URL or protocol-relative). */
    public static boolean isExternal(String url) {
        if (url == null) {
            return false;
        }
        String u = url.trim().toLowerCase(Locale.ROOT);
        return u.startsWith("http://") || u.startsWith("https://") || u.startsWith("//");
    }

    /** HTML-escapes text for element content and double-quoted attributes. */
    public static String html(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&#39;"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Keeps only letters, digits, _, - and spaces, so a configured CSS/icon class cannot break out of the attribute. */
    public static String cssClasses(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        return CSS_CLASSES.matcher(t).matches() ? t : t.replaceAll("[^A-Za-z0-9_\\- ]", "");
    }

    // ------------------------------------------------------------------ rendering

    /** Normalises a target property value ("blank", "_blank", "self", ...) to an HTML target. */
    public static String target(String t) {
        if (t == null) {
            return "_self";
        }
        switch (t.trim().toLowerCase(Locale.ROOT)) {
            case "blank": case "_blank": case "new": return "_blank";
            case "parent": case "_parent": return "_parent";
            case "top": case "_top": return "_top";
            default: return "_self";
        }
    }

    /** CSS classes for a display style. */
    public static String styleClasses(String style) {
        if (style == null) {
            return "cl-link";
        }
        switch (style) {
            case "button": return "cl-link btn btn-primary btn-sm";
            case "buttonSecondary": return "cl-link btn btn-secondary btn-sm";
            case "buttonOutline": return "cl-link btn btn-outline-primary btn-sm";
            case "badge": return "cl-link badge badge-primary";
            default: return "cl-link";
        }
    }

    /** Inline style for a display style, so it looks right whatever the theme defines. */
    public static String styleInline(String style) {
        if (style == null) {
            return "";
        }
        switch (style) {
            case "button": case "buttonSecondary": case "buttonOutline":
                return "display:inline-flex;align-items:center;gap:6px;height:auto;min-height:32px;"
                        + "white-space:normal;text-align:left;line-height:1.35;padding-top:5px;padding-bottom:5px";
            case "badge":
                return "display:inline-flex;align-items:center;gap:4px;padding:2px 10px;border-radius:999px;"
                        + "background:#1677ff;color:#fff;font-size:12px;font-weight:500;line-height:1.6;text-decoration:none";
            default:
                return "";
        }
    }

    /**
     * Builds an anchor. When the URL is empty or unsafe the text is returned without a link (or an empty string when
     * hideWhenEmpty is set). Text is escaped here; the icon is a class list such as "fas fa-external-link-alt".
     */
    public static String anchor(String url, String text, String target, String style, String icon, String tooltip,
                                boolean showExternalIcon, boolean hideWhenEmpty, String extraClass) {
        String label = text == null ? "" : text.trim();
        boolean usable = url != null && !url.trim().isEmpty() && isSafeUrl(url);
        if (!usable) {
            return hideWhenEmpty ? "" : html(label);
        }
        url = url.trim();
        if (label.isEmpty()) {
            label = url;
        }
        String t = target(target);
        String cls = styleClasses(style);
        String extra = cssClasses(extraClass);
        if (!extra.isEmpty()) {
            cls += " " + extra;
        }
        StringBuilder a = new StringBuilder("<a href=\"").append(html(url)).append("\" class=\"").append(cls).append('"');
        String inline = styleInline(style);
        if (!inline.isEmpty()) {
            a.append(" style=\"").append(inline).append('"');
        }
        if (!"_self".equals(t)) {
            a.append(" target=\"").append(t).append('"');
        }
        if ("_blank".equals(t)) {
            a.append(" rel=\"noopener noreferrer\"");
        }
        if (tooltip != null && !tooltip.trim().isEmpty()) {
            a.append(" title=\"").append(html(tooltip.trim())).append('"');
        }
        a.append('>');
        String ic = cssClasses(icon);
        if (!ic.isEmpty()) {
            a.append("<i class=\"").append(ic).append("\" aria-hidden=\"true\"></i> ");
        }
        a.append(html(label));
        if (showExternalIcon && "_blank".equals(t)) {
            a.append(" <i class=\"fas fa-external-link-alt cl-ext\" aria-hidden=\"true\" style=\"font-size:.75em;opacity:.7\"></i>");
        }
        a.append("</a>");
        return a.toString();
    }
}
