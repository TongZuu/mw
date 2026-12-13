package com.example.configuration;

import com.example.mclaim.properties.PartnerProperties;
import com.example.mclaim.security.PartnerAuthEntryPoint;
import com.example.mclaim.security.PartnerAuthFilter;
import com.example.mclaim.service.PartnerClientCacheService;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

/**
 * Every endpoint needs a known, active partner (401 otherwise).
 * Each endpoint then checks its permission code with @PreAuthorize (403 otherwise).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            PartnerClientCacheService partnerClientCacheService,
                                            PartnerProperties partnerProperties,
                                            PartnerAuthEntryPoint partnerAuthEntryPoint) throws Exception {
        PartnerAuthFilter partnerAuthFilter =
                new PartnerAuthFilter(partnerClientCacheService, partnerProperties.getClientIdSource(),
                        partnerProperties.getClients(), partnerProperties.getDefaultClientId());

        return http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(partnerAuthFilter, AnonymousAuthenticationFilter.class)
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(partnerAuthEntryPoint))
                .authorizeHttpRequests(authorize -> authorize
                        // Without this, an error inside a request is rendered as 401 instead of its real status.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // Add other public paths here (for example swagger), if any.
                        .requestMatchers("/actuator/health/**").permitAll()
                        .anyRequest().authenticated())
                .build();
    }
}
