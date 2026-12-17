package org.sopt.makers.clients.juso.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(JusoClientProperties.class)
public class JusoConfig {
  @Bean
  RestClient jusoRestClient(JusoClientProperties properties) {
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(3000);
    factory.setReadTimeout(3000);
    return RestClient.builder().requestFactory(factory).baseUrl(properties.url()).build();
  }
}
