package com.explorenext.social.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient bookingWebClient(AppProperties props) {
        return WebClient.builder().baseUrl(props.getBookingService().getBaseUrl()).build();
    }
}
