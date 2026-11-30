package cp.campus.todolist.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
public class CorsConfig {
    @Bean
    public UrlBasedCorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins}") String allowedOrigins){
        CorsConfiguration configuration = new CorsConfiguration();

        configuration
                .setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                        .map(String::trim).filter(origin -> !origin.isEmpty())
                        .toList());

        configuration.setAllowedHeaders(List.of("Authorization","Content-Type","Accept"));

        configuration.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));

        configuration.setExposedHeaders(List.of("Location","WWW-Authenticate"));

        configuration.setAllowCredentials(false);

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",configuration
        );

        return source;
    }
}
