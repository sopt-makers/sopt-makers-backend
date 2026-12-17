package org.sopt.makers.clients.juso.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "external.juso")
public record JusoClientProperties(
    @DefaultValue("https://business.juso.go.kr") String url, String searchKey, String coordKey) {}
