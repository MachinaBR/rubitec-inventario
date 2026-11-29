package co.rubitec.inventario;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
import java.util.*;

@Configuration
@EnableMethodSecurity
public class SeguridadConfig {
    @Bean PasswordEncoder codificadorDeClaves() {
        return new BCryptPasswordEncoder();
    }

    @Bean UserDetailsService usuarios(@Value("${app.admin-user}") String admin,
                                     @Value("${app.admin-password}") String adminPassword,
                                     @Value("${app.tecnico-user}") String tecnico,
                                     @Value("${app.tecnico-password}") String tecnicoPassword,
                                     PasswordEncoder encoder) {
        if (adminPassword.length() < 12 || tecnicoPassword.length() < 12 || admin.equals(tecnico))
            throw new IllegalStateException("Configura dos usuarios diferentes y ADMIN_PASSWORD/TECNICO_PASSWORD de al menos 12 caracteres.");
        return new InMemoryUserDetailsManager(
            User.withUsername(admin).password(encoder.encode(adminPassword)).roles("ADMIN").build(),
            User.withUsername(tecnico).password(encoder.encode(tecnicoPassword)).roles("TECNICO").build());
    }
    @Bean SecurityFilterChain filtros(HttpSecurity http,
                                      UrlBasedCorsConfigurationSource corsConfigurationSource) throws Exception {
        // API sin cookies ni sesión. La UI envía explícitamente Authorization en cada petición.
        http.csrf(c -> c.disable())
            .cors(c -> c.configurationSource(corsConfigurationSource))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/health", "/error").permitAll().anyRequest().authenticated())
            .httpBasic(b -> b.authenticationEntryPoint((req, res, ex) -> {
                res.setStatus(401); res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"mensaje\":\"Usuario o contraseña incorrectos.\",\"estado\":401}");
            }))
            .exceptionHandling(e -> e.accessDeniedHandler((req, res, ex) -> {
                res.setStatus(403); res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"mensaje\":\"Tu perfil no tiene permiso para esta operación.\",\"estado\":403}");
            }));
        return http.build();
    }
    @Bean UrlBasedCorsConfigurationSource corsConfigurationSource(@Value("${app.cors-origins}") String origenes) {
        var c = new CorsConfiguration();
        c.setAllowedOrigins(Arrays.stream(origenes.split(",")).map(String::strip).filter(s -> !s.isBlank()).toList());
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        c.setAllowCredentials(false);
        var source = new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**", c); return source;
    }
}
