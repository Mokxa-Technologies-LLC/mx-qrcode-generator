package com.mokxa.joget.customlink;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LinkUtilTest {

    private static final Map<String, String> VALUES = new HashMap<>();
    static {
        VALUES.put("name", "A & B / C");
        VALUES.put("path", "docs/x");
        VALUES.put("id", "42");
    }

    @Test
    void fillsUrlTokensEncodedAndRaw() {
        assertEquals("https://x.io/docs/x?q=A%20%26%20B%20%2F%20C&id=42&missing=",
                LinkUtil.fillUrl("https://x.io/{!path}?q={name}&id={id}&missing={nope}", VALUES::get));
    }

    @Test
    void fillsTextRaw() {
        assertEquals("Open A & B / C (42)", LinkUtil.fillText("Open {name} ({id})", VALUES::get));
        assertEquals(Arrays.asList("name", "id"), LinkUtil.tokens("{name}{!id}{name}"));
    }

    @Test
    void appendsParamsBeforeFragment() {
        List<String[]> p = Arrays.asList(new String[]{"q", "a b"}, new String[]{"empty", ""}, new String[]{"", "x"});
        assertEquals("/page?x=1&q=a%20b#top", LinkUtil.appendParams("/page?x=1#top", p, true));
        assertEquals("/page?q=a%20b&empty=", LinkUtil.appendParams("/page", p, false));
        assertEquals("/page?q=a%20b", LinkUtil.appendParams("/page?", p, true));
    }

    @Test
    void refusesUnsafeSchemes() {
        assertTrue(LinkUtil.isSafeUrl("https://example.com/a:b"));
        assertTrue(LinkUtil.isSafeUrl("mailto:a@b.c"));
        assertTrue(LinkUtil.isSafeUrl("/jw/web/userview/app/v/_/menu?id=1"));
        assertTrue(LinkUtil.isSafeUrl("menu?time=10:30"));
        assertTrue(LinkUtil.isSafeUrl("//cdn.example.com/x"));
        assertFalse(LinkUtil.isSafeUrl("javascript:alert(1)"));
        assertFalse(LinkUtil.isSafeUrl(" JaVa\tScRiPt:alert(1)"));
        assertFalse(LinkUtil.isSafeUrl("data:text/html,<b>x</b>"));
        assertFalse(LinkUtil.isSafeUrl("vbscript:x"));
        assertFalse(LinkUtil.isSafeUrl(""));
    }

    @Test
    void buildsEscapedAnchor() {
        String a = LinkUtil.anchor("https://x.io/?a=1&b=2", "<b>Hi</b>", "blank", "button", "fas fa-link\" onclick=\"x",
                "Tip \"q\"", true, false, null);
        assertTrue(a.startsWith("<a href=\"https://x.io/?a=1&amp;b=2\" class=\"cl-link btn btn-primary btn-sm\" style=\"" + LinkUtil.styleInline("button") + "\" target=\"_blank\" rel=\"noopener noreferrer\" title=\"Tip &quot;q&quot;\">"), a);
        assertTrue(a.contains("<i class=\"fas fa-link onclickx\""), a);
        assertTrue(a.contains("&lt;b&gt;Hi&lt;/b&gt;"), a);
        assertTrue(a.contains("fa-external-link-alt"), a);
    }

    @Test
    void unsafeOrEmptyUrlFallsBackToText() {
        assertEquals("Click", LinkUtil.anchor("javascript:alert(1)", "Click", "self", "link", null, null, false, false, null));
        assertEquals("", LinkUtil.anchor("", "Click", "self", "link", null, null, false, true, null));
        assertEquals("<a href=\"/x\" class=\"cl-link\">/x</a>", LinkUtil.anchor("/x", "", "self", "link", null, null, true, false, null));
    }
}
