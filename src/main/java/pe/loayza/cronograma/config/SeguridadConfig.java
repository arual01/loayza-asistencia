package pe.loayza.cronograma.config;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad (ADR-007):
 *  - App de marcación y /api: enlace global, sin login.
 *  - Panel: vive en una RUTA SECRETA (variable ADMIN_RUTA) y además pide usuario y
 *    contraseña. Sesión de servidor con cookie HttpOnly (JavaScript no puede leerla) y
 *    protección CSRF en todos los formularios.
 */
@Configuration
public class SeguridadConfig {

    @Bean
    public SecurityFilterChain filtros(HttpSecurity http, ReglasNegocio reglas) throws Exception {
        String base = reglas.baseAdmin();
        http
            .authorizeHttpRequests(a -> a
                .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                .requestMatchers(base + "/login").permitAll()
                .requestMatchers(base, base + "/**").hasRole("ADMIN")
                .anyRequest().permitAll())
            .formLogin(f -> f
                .loginPage(base + "/login")
                .loginProcessingUrl(base + "/login")
                .defaultSuccessUrl(base, true)
                .failureUrl(base + "/login?error")
                .permitAll())
            .logout(l -> l
                .logoutUrl(base + "/salir")
                .logoutSuccessUrl(base + "/login?salio"))
            // La API de marcación no usa cookies de sesión: CSRF no aplica allí.
            .csrf(c -> c.ignoringRequestMatchers("/api/**"))
            .headers(h -> h.referrerPolicy(r -> r.policy(
                    org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)));
        return http.build();
    }

    @Bean
    public PasswordEncoder codificador() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService administradoras(@Value("${loayza.admin.usuario}") String usuario,
                                              @Value("${loayza.admin.clave:}") String clave,
                                              PasswordEncoder codificador) {
        if (clave == null || clave.length() < 8) {
            throw new IllegalStateException(
                    "Falta ADMIN_CLAVE (mínimo 8 caracteres). Defínela como variable de entorno o en el archivo .env");
        }
        return new InMemoryUserDetailsManager(
                User.withUsername(usuario).password(codificador.encode(clave)).roles("ADMIN").build());
    }
}
