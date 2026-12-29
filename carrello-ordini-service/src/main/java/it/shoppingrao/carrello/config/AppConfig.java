package it.shoppingrao.carrello.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Configuration
public class AppConfig {

    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder,
                                     @Value("${archivio.service.base-url}") String archivioBaseUrl) {
        return builder
                .rootUri(archivioBaseUrl)
                .connectTimeout(Duration.ofSeconds(4))
                .readTimeout(Duration.ofSeconds(6))
                .build();
    }
}
