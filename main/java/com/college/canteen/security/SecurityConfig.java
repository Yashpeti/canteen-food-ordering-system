package com.college.canteen.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    // Used to hash passwords before saving and to check them at login
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
            // CSRF protection is switched off to keep this college project simple
            .csrf(csrf -> csrf.disable())

            .authorizeHttpRequests(auth -> auth
                // 1. Pages and files of the frontend are public (the APIs below are protected)
                .requestMatchers("/", "/*.html", "/*.css", "/*.js", "/favicon.ico", "/error").permitAll()

                // 2. Creating a new customer account is public
                .requestMatchers(HttpMethod.POST, "/auth/register").permitAll()

                // 3. Anyone logged in can view the menu
                .requestMatchers(HttpMethod.GET, "/foods", "/foods/**").authenticated()

                // 4. Only ADMIN can add / edit / delete food
                .requestMatchers("/foods", "/foods/**").hasRole("ADMIN")

                // 5. Only ADMIN can see and add customers
                .requestMatchers("/customers", "/customers/**").hasRole("ADMIN")

                // 6. Only a customer (USER) can place an order
                .requestMatchers(HttpMethod.POST, "/orders").hasRole("USER")

                // 6b. A customer can pay for his or her own order (dummy payment)
                .requestMatchers(HttpMethod.POST, "/orders/*/pay").hasRole("USER")

                // 6c. A customer can read his or her own SMS messages
                .requestMatchers("/messages/**").hasRole("USER")

                // 7. Viewing orders: ADMIN sees all, USER sees own (checked in OrderService)
                .requestMatchers(HttpMethod.GET, "/orders", "/orders/**").authenticated()

                // 8. A customer (USER) can cancel his or her own PENDING order
                .requestMatchers(HttpMethod.PATCH, "/orders/*/cancel").hasRole("USER")

                // 9. Only ADMIN can change order status
                .requestMatchers(HttpMethod.PATCH, "/orders/**").hasRole("ADMIN")

                // 10. Dashboard is for ADMIN only
                .requestMatchers("/admin/**").hasRole("ADMIN")

                // 11. Everything else needs a login
                .anyRequest().authenticated())

            // Login: POST /login with fields "username" (email) and "password"
            .formLogin(form -> form
                .loginPage("/login.html")
                .loginProcessingUrl("/login")
                .successHandler((request, response, authentication) -> {
                    response.setStatus(200);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"message\":\"Login successful\"}");
                })
                .failureHandler((request, response, exception) -> {
                    response.setStatus(401);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"status\":401,\"message\":\"Invalid email or password\"}");
                })
                .permitAll())

            // Logout: POST /logout
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessHandler((request, response, authentication) -> response.setStatus(200)))

            // Basic Auth lets Postman log in with email + password
            .httpBasic(Customizer.withDefaults())

            // JSON messages instead of redirects / HTML pages
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(401);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"status\":401,\"message\":\"Please log in first\"}");
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(403);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"status\":403,\"message\":\"You do not have permission to do this\"}");
                }));

        return http.build();
    }
}
