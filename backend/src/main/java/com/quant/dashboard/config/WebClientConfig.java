package com.quant.dashboard.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {
  @Bean
  WebClient webClient(WebClient.Builder builder) {
    return builder
        .defaultHeader(HttpHeaders.USER_AGENT, "crypto-quant-dashboard/0.1")
        .build();
  }
}
