package com.mokxa.joget.customlink;

import org.joget.apps.app.service.AppPluginUtil;
import org.joget.apps.app.service.AppUtil;
import org.joget.apps.datalist.model.DataList;
import org.joget.apps.datalist.model.DataListColumn;
import org.joget.apps.datalist.model.DataListColumnFormatDefault;
import org.joget.apps.datalist.service.DataListService;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Datalist column formatter that turns each cell into a hyperlink. The URL and the link text are templates in which
 * {columnName} is replaced by that row's column value ({value} is this column's own value), plus hash variables.
 * Extra query parameters can be listed in a grid.
 */
public class CustomLinkFormatter extends DataListColumnFormatDefault {

    @Override
    public String getName() {
        return "Custom Link Formatter";
    }

    @Override
    public String getVersion() {
        return Activator.VERSION;
    }

    @Override
    public String getDescription() {
        return AppPluginUtil.getMessage("customlink.formatter.desc", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getLabel() {
        return AppPluginUtil.getMessage("customlink.formatter.label", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getClassName() {
        return getClass().getName();
    }

    @Override
    public String getPropertyOptions() {
        return AppUtil.readPluginResource(getClassName(), "/properties/CustomLinkFormatter.json", null, true, Activator.MESSAGES);
    }

    @Override
    public String format(DataList dataList, DataListColumn column, Object row, Object value) {
        String cell = value == null ? "" : value.toString();
        Function<String, String> resolver = name -> {
            if ("value".equals(name)) {
                return cell;
            }
            Object v = DataListService.evaluateColumnValueFromRow(row, name);
            return v == null ? "" : v.toString();
        };

        if (cell.trim().isEmpty() && "true".equals(getPropertyString("hideWhenEmpty"))) {
            return "";
        }

        String url = LinkUtil.fillUrl(Hash.url(getPropertyString("url")), resolver).trim();
        List<String[]> params = new ArrayList<>();
        for (String[] p : LinkUtil.gridPairs(getProperty("parameters"), "name", "value")) {
            params.add(new String[]{p[0], LinkUtil.fillText(Hash.text(p[1]), resolver)});
        }
        url = LinkUtil.appendParams(url, params, "true".equals(getPropertyString("skipEmptyParams")));

        String textTemplate = getPropertyString("linkText");
        String text = (textTemplate == null || textTemplate.trim().isEmpty())
                ? cell : LinkUtil.fillText(Hash.text(textTemplate), resolver);
        String tooltip = LinkUtil.fillText(Hash.text(getPropertyString("tooltip")), resolver);

        return LinkUtil.anchor(url, text, getPropertyString("target"), getPropertyString("style"),
                getPropertyString("icon"), tooltip, "true".equals(getPropertyString("externalIcon")),
                false, getPropertyString("cssClass"));
    }
}
