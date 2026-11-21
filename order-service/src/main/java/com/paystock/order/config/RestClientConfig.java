package com.paystock.order.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class RestClientConfig {

    @Value("${payment-service.url:http://localhost:8081}")
    private String paymentServiceUrl;

    @Value("${payment-service.connect-timeout:3s}")
    private Duration connectTimeout;

    @Value("${payment-service.read-timeout:5s}")
    private Duration readTimeout;

    @Bean
    public RestClient paymentRestClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(readTimeout);

        return RestClient.builder()
                .baseUrl(paymentServiceUrl)
                .requestFactory(requestFactory)
                .build();
    }
}
