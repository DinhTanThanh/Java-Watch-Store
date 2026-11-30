package com.example.demo.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final CustomOAuth2UserService customOAuth2UserService;

    public SecurityConfig(CustomUserDetailsService userDetailsService, @org.springframework.context.annotation.Lazy CustomOAuth2UserService customOAuth2UserService) {
        this.userDetailsService = userDetailsService;
        this.customOAuth2UserService = customOAuth2UserService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/bangdieukhien/**", "/quanlykho/**", "/admin/concierge/**", "/quanlybaocao/**", "/admin/baocao/**").hasAuthority("ROLE_ADMIN")
                .requestMatchers("/user/**", "/thongtincanhan", "/thongtincanhan/concierge/**", "/giohang").hasAnyAuthority("ROLE_USER", "ROLE_ADMIN")
                .requestMatchers("/dangnhap", "/dangnhap-error", "/dangky", "/css/**", "/js/**", "/images/**", "/uploads/**", "/", "/home", "/cuahang", "/chitietsanpham", "/bosuatap", "/bomay", "/disan", "/api/auth/forgot-password/**", "/api/products/**", "/api/giohang/them").permitAll()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/dangnhap")
                .loginProcessingUrl("/dangnhap")
                .defaultSuccessUrl("/", true)
                .failureForwardUrl("/dangnhap-error")
                .permitAll()
            )
            .oauth2Login(oauth2 -> oauth2
                .loginPage("/dangnhap")
                .userInfoEndpoint(userInfo -> userInfo
                    .userService(customOAuth2UserService)
                )
                .defaultSuccessUrl("/", true)
                .failureHandler((request, response, exception) -> {
                    System.out.println("OAUTH2 ERROR: " + exception.getMessage());
                    exception.printStackTrace();
                    String msg = java.net.URLEncoder.encode(exception.getMessage() != null ? exception.getMessage() : "Unknown Error", "UTF-8");
                    response.sendRedirect("/dangnhap?error=" + msg);
                })
            )
            .logout(logout -> logout
                .logoutUrl("/dangxuat")
                .logoutSuccessUrl("/dangnhap?logout")
                .permitAll()
            )
            .rememberMe(remember -> remember
                .key("uniqueAndSecretHorologeRememberMeKey")
                .tokenValiditySeconds(86400 * 30) // 30 days
                .userDetailsService(userDetailsService)
                .rememberMeParameter("remember-me")
            )
            .exceptionHandling(exception -> exception
                .authenticationEntryPoint((request, response, authException) -> {
                    response.sendRedirect("/dangnhap?loginRequired");
                })
                .accessDeniedPage("/403")
            );
        
        return http.build();
    }
}
