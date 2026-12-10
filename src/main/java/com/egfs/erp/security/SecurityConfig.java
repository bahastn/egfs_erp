package com.egfs.erp.security;

import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityAuditListener auditListener) throws Exception {
        http.authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/login", "/error", "/css/**", "/js/**", "/webjars/**").permitAll()
                        .requestMatchers("/configuration/**").hasAuthority("GROUP_WRITE")
                        .requestMatchers(HttpMethod.POST, "/accounts/**").hasAuthority("ACCOUNT_WRITE")
                        .requestMatchers("/accounts/*/new", "/accounts/*/*/edit").hasAuthority("ACCOUNT_WRITE")
                        .requestMatchers("/accounts/**").hasAnyAuthority("ACCOUNT_READ", "ACCOUNT_WRITE")
                        .requestMatchers(HttpMethod.POST, "/journals/**").hasAuthority("ACCOUNT_WRITE")
                        .requestMatchers("/journals/*/new", "/journals/*/*/edit").hasAuthority("ACCOUNT_WRITE")
                        .requestMatchers("/journals/**").hasAnyAuthority("ACCOUNT_READ", "ACCOUNT_WRITE")
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", false).permitAll())
                .logout(logout -> logout.addLogoutHandler(auditListener).logoutSuccessUrl("/login?logout").permitAll())
                .sessionManagement(session -> session.sessionFixation(fixation -> fixation.migrateSession())
                        .maximumSessions(1).maxSessionsPreventsLogin(false));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
