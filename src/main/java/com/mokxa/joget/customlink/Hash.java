package com.mokxa.joget.customlink;

import org.joget.apps.app.service.AppUtil;
import org.joget.commons.util.StringUtil;

/** Hash-variable processing. Templates are processed before {token} values go in, so data never runs as a hash variable. */
final class Hash {

    private Hash() {
    }

    /** Processes hash variables in a URL template; values are URL-encoded. */
    static String url(String template) {
        return process(template, StringUtil.TYPE_URL);
    }

    /** Processes hash variables in text (the caller HTML-escapes the result). */
    static String text(String template) {
        return process(template, null);
    }

    private static String process(String s, String escape) {
        if (s == null) {
            return "";
        }
        if (s.indexOf('#') < 0) {
            return s;
        }
        return AppUtil.processHashVariable(s, null, escape, null);
    }
}
