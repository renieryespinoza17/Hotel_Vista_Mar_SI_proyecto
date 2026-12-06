package hn.unah.hotelvistamar.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad del sistema:
 *  - Inicio de sesión con usuario y contraseña (RF-01).
 *  - Acceso por rol (RF-02, RNF-02): cada módulo indica qué roles pueden entrar.
 *  - Contraseñas con BCrypt (RNF-01) y sesión que expira a los 15 minutos (RNF-10).
 *  - Entradas, salidas e intentos fallidos quedan en la bitácora (RF-21).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final LoginSuccessHandler successHandler;
    private final LoginFailureHandler failureHandler;
    private final LogoutBitacoraHandler logoutHandler;

    public SecurityConfig(LoginSuccessHandler successHandler, LoginFailureHandler failureHandler,
                          LogoutBitacoraHandler logoutHandler) {
        this.successHandler = successHandler;
        this.failureHandler = failureHandler;
        this.logoutHandler = logoutHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/vendor/**", "/img/**", "/fonts/**", "/js/**", "/favicon.ico", "/favicon.svg", "/error/**", "/error").permitAll()
                // Paso 2: usuarios, clientes y habitaciones
                .requestMatchers("/usuarios/**", "/tipos-habitacion/**").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.GET, "/habitaciones").hasAnyRole("ADMINISTRADOR", "RECEPCIONISTA")
                .requestMatchers("/habitaciones/**").hasRole("ADMINISTRADOR")
                .requestMatchers("/clientes/**").hasAnyRole("ADMINISTRADOR", "RECEPCIONISTA")
                // Paso 3: catálogos y reservaciones
                .requestMatchers("/catalogos/**").hasRole("ADMINISTRADOR")
                .requestMatchers("/reservaciones/**").hasAnyRole("ADMINISTRADOR", "RECEPCIONISTA")
                // Paso 4: estadías, caja y facturas. Anular una factura es solo del administrador (RF-34)
                .requestMatchers(HttpMethod.POST, "/facturas/*/anular").hasRole("ADMINISTRADOR")
                .requestMatchers("/estadias/**", "/caja/**", "/facturas/**").hasAnyRole("ADMINISTRADOR", "RECEPCIONISTA")
                // Paso 5: eventos y tareas. Asignar o cancelar tareas es de recepción y administración
                .requestMatchers("/eventos/**").hasAnyRole("ADMINISTRADOR", "RECEPCIONISTA")
                .requestMatchers(HttpMethod.POST, "/tareas/*/asignar", "/tareas/*/cancelar").hasAnyRole("ADMINISTRADOR", "RECEPCIONISTA")
                .requestMatchers("/tareas/**").hasAnyRole("ADMINISTRADOR", "RECEPCIONISTA", "MANTENIMIENTO")
                // Paso 6: reportes del gerente y bitácora (RNF-02: el recepcionista no ve reportes de ingresos)
                .requestMatchers("/reportes/**", "/bitacora/**").hasRole("ADMINISTRADOR")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("username")
                .passwordParameter("password")
                .successHandler(successHandler)
                .failureHandler(failureHandler)
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .addLogoutHandler(logoutHandler)
                .logoutSuccessUrl("/login?salir")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID"))
            .sessionManagement(session -> session
                .invalidSessionUrl("/login?expirada"))
            .exceptionHandling(ex -> ex.accessDeniedPage("/error/403"));
        return http.build();
    }
}
