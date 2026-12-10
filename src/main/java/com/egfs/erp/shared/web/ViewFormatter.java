package com.egfs.erp.shared.web;

import com.egfs.erp.shared.config.ViewFormatProperties;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component("formats")
public class ViewFormatter {

    private final ViewFormatProperties properties;

    public ViewFormatter(ViewFormatProperties properties) {
        this.properties = properties;
    }

    public String dateTime(LocalDateTime value) {
        if (value == null) {
            return "—";
        }
        Locale locale = LocaleContextHolder.getLocale();
        return value.format(DateTimeFormatter.ofPattern(properties.dateTimePattern(), locale));
    }

    public String number(BigDecimal value) {
        if (value == null) {
            return "—";
        }
        Locale locale = LocaleContextHolder.getLocale();
        return new DecimalFormat(properties.numberPattern(), DecimalFormatSymbols.getInstance(locale)).format(value);
    }
}
