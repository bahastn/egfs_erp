package com.egfs.erp.shared.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.util.UriComponentsBuilder;

@ControllerAdvice
public class LocaleNavigationAdvice {

    @ModelAttribute("localeUrls")
    public LocaleUrls localeUrls(HttpServletRequest request) {
        return new LocaleUrls(localeUrl(request, "en"), localeUrl(request, "ar"));
    }

    private String localeUrl(HttpServletRequest request, String language) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(request.getRequestURI());
        request.getParameterMap().forEach((name, values) -> {
            if (!"lang".equals(name)) {
                builder.queryParam(name, (Object[]) values);
            }
        });
        return builder.replaceQueryParam("lang", language).encode().toUriString();
    }

    public record LocaleUrls(String english, String arabic) {
    }
}
