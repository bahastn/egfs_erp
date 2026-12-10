package com.egfs.erp.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "egfs.ui")
public record ViewFormatProperties(String dateTimePattern, String numberPattern) {
}
