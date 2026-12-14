package com.mokxa.joget.customlink;

import org.joget.apps.app.service.AppPluginUtil;
import org.joget.apps.app.service.AppUtil;
import org.joget.apps.form.model.Element;
import org.joget.apps.form.model.Form;
import org.joget.apps.form.model.FormBuilderPaletteElement;
import org.joget.apps.form.model.FormData;
import org.joget.apps.form.model.FormRow;
import org.joget.apps.form.model.FormRowSet;
import org.joget.apps.form.service.FormUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Form element that shows a hyperlink or link button. The URL, the link text and the query parameters are templates:
 * {fieldId} is replaced by the value of another field in the same form, and hash variables (#currentUser.username#,
 * #requestParam.id#, #form.table.field#, ...) are processed. The link updates in the browser while the user edits the
 * referenced fields, and the resolved URL can be saved in this field's column.
 */
public class CustomLinkField extends Element implements FormBuilderPaletteElement {

    @Override
    public String getName() {
        return "Custom Link";
    }

    @Override
    public String getVersion() {
        return Activator.VERSION;
    }

    @Override
    public String getDescription() {
        return AppPluginUtil.getMessage("customlink.field.desc", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getLabel() {
        return AppPluginUtil.getMessage("customlink.field.label", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getClassName() {
        return getClass().getName();
    }

    @Override
    public String getPropertyOptions() {
        return AppUtil.readPluginResource(getClassName(), "/properties/CustomLinkField.json", null, true, Activator.MESSAGES);
    }

    @Override
    public String getFormBuilderCategory() {
        return "Custom";
    }

    @Override
    public int getFormBuilderPosition() {
        return 910;
    }

    @Override
    public String getFormBuilderIcon() {
        return "<i class=\"fas fa-link\"></i>";
    }

    @Override
    public String getFormBuilderTemplate() {
        return "<label class='label'>Custom Link</label>"
                + "<span style='color:#1677ff;text-decoration:underline'><i class='fas fa-link'></i> Open link</span>";
    }

    @Override
    public String getDefaultPropertyValues() {
        return "{\"label\":\"Link\",\"url\":\"\",\"linkText\":\"Open link\",\"target\":\"blank\",\"style\":\"link\","
                + "\"icon\":\"fas fa-link\",\"externalIcon\":\"true\",\"liveUpdate\":\"true\",\"skipEmptyParams\":\"true\"}";
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public String renderTemplate(FormData formData, Map dataModel) {
        String urlTemplate = Hash.url(getPropertyString("url")).trim();
        String textTemplate = Hash.text(getPropertyString("linkText"));
        String tooltipTemplate = Hash.text(getPropertyString("tooltip"));
        List<String[]> paramTemplates = new ArrayList<>();
        for (String[] p : LinkUtil.gridPairs(getProperty("parameters"), "name", "value")) {
            paramTemplates.add(new String[]{p[0], Hash.text(p[1])});
        }

        Function<String, String> resolver = fieldResolver(formData);
        String url = buildUrl(urlTemplate, paramTemplates, resolver);
        String text = LinkUtil.fillText(textTemplate, resolver);
        String tooltip = LinkUtil.fillText(tooltipTemplate, resolver);
        boolean hideWhenEmpty = "true".equals(getPropertyString("hideWhenEmpty"));
        String html = LinkUtil.anchor(url, text, getPropertyString("target"), getPropertyString("style"),
                getPropertyString("icon"), tooltip, "true".equals(getPropertyString("externalIcon")), hideWhenEmpty,
                getPropertyString("cssClass"));

        // Map each {fieldId} token to the HTML name of that field so the browser can watch it.
        Map<String, String> watch = new LinkedHashMap<>();
        boolean readonly = FormUtil.isReadonly(this, formData);
        if (!readonly && "true".equals(getPropertyString("liveUpdate"))) {
            Form root = FormUtil.findRootForm(this);
            List<String> ids = new ArrayList<>(LinkUtil.tokens(urlTemplate));
            ids.addAll(LinkUtil.tokens(textTemplate));
            ids.addAll(LinkUtil.tokens(tooltipTemplate));
            for (String[] p : paramTemplates) {
                ids.addAll(LinkUtil.tokens(p[1]));
            }
            for (String id : ids) {
                Element el = root == null ? null : FormUtil.findElement(id, root, formData);
                if (el != null && !watch.containsKey(id)) {
                    watch.put(id, FormUtil.getElementParameterName(el));
                }
            }
        }

        dataModel.put("linkHtml", html);
        dataModel.put("linkUrl", url);
        dataModel.put("linkUrlTemplate", urlTemplate);
        dataModel.put("linkTextTemplate", textTemplate);
        dataModel.put("linkTooltipTemplate", tooltipTemplate);
        dataModel.put("linkParams", paramTemplates);
        dataModel.put("linkWatch", watch);
        dataModel.put("linkTarget", LinkUtil.target(getPropertyString("target")));
        dataModel.put("linkClasses", (LinkUtil.styleClasses(getPropertyString("style")) + " "
                + LinkUtil.cssClasses(getPropertyString("cssClass"))).trim());
        dataModel.put("linkInline", LinkUtil.styleInline(getPropertyString("style")));
        dataModel.put("linkIcon", LinkUtil.cssClasses(getPropertyString("icon")));
        dataModel.put("linkStore", "true".equals(getPropertyString("storeUrl")));
        dataModel.put("value", url);
        return FormUtil.generateElementHtml(this, formData, "customLinkField.ftl", dataModel);
    }

    /** Stores the resolved URL in this field's column when "Save URL" is ticked. */
    @Override
    public FormRowSet formatData(FormData formData) {
        if (!"true".equals(getPropertyString("storeUrl"))) {
            return null;
        }
        String id = getPropertyString(FormUtil.PROPERTY_ID);
        if (id == null || id.isEmpty()) {
            return null;
        }
        List<String[]> paramTemplates = new ArrayList<>();
        for (String[] p : LinkUtil.gridPairs(getProperty("parameters"), "name", "value")) {
            paramTemplates.add(new String[]{p[0], Hash.text(p[1])});
        }
        String url = buildUrl(Hash.url(getPropertyString("url")).trim(), paramTemplates, fieldResolver(formData));
        FormRow row = new FormRow();
        row.setProperty(id, LinkUtil.isSafeUrl(url) ? url : "");
        FormRowSet rs = new FormRowSet();
        rs.add(row);
        return rs;
    }

    private String buildUrl(String urlTemplate, List<String[]> paramTemplates, Function<String, String> resolver) {
        String url = LinkUtil.fillUrl(urlTemplate, resolver).trim();
        List<String[]> params = new ArrayList<>();
        for (String[] p : paramTemplates) {
            params.add(new String[]{p[0], LinkUtil.fillText(p[1], resolver)});
        }
        return LinkUtil.appendParams(url, params, "true".equals(getPropertyString("skipEmptyParams")));
    }

    private Function<String, String> fieldResolver(FormData formData) {
        Form root = FormUtil.findRootForm(this);
        return id -> {
            Element el = root == null ? null : FormUtil.findElement(id, root, formData);
            String v = el == null ? null : FormUtil.getElementPropertyValue(el, formData);
            return v == null ? "" : v;
        };
    }
}
