package com.example.demo.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter){
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception{
        //if API is stateless crsf will be disabled for cookies
        http.csrf(csrf -> csrf.disable());

        //allow h2 console connection
        //http.headers(headers -> headers.frameOptions(frame -> frame.disable()));

        //make the session stateless .. remember nobody
        http.sessionManagement(httpSecuritySessionManagementConfigurer ->
                httpSecuritySessionManagementConfigurer.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        //set url access rules
        http.authorizeHttpRequests(auth -> {
            auth.requestMatchers("/api/v1/auth/**", "/api/v1/auth/**","/v3/api-docs/**",
                    "/swagger-ui/**", "/swagger-ui.html").permitAll();
            //auth.requestMatchers("/h2-console/**").permitAll();
            // to authorize for H2 console
            auth.anyRequest().authenticated();
        });

        // register our jwt filter
        http.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        //build and return the security chain
        return http.build();
    }
}