package ma.ensam.gestiontaxis.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/login", "/css/**", "/js/**", "/images/**", "/webjars/**", "/error").permitAll()
                        // Modules 1, 2, 3 et 6 (Administration, Référentiel, Historique)
                        .requestMatchers("/admin/**").hasRole("RESPONSABLE_STATION")
                        .requestMatchers("/historique/**").hasAnyRole("DELEGUE", "RESPONSABLE_STATION")
                        .requestMatchers("/taxis/*/etat", "/chauffeurs/*/etat").hasRole("RESPONSABLE_STATION")
                        .requestMatchers("/taxis/*/chauffeur").hasRole("COURTIER")
                        .requestMatchers("/taxis/nouveau", "/chauffeurs/nouveau").hasAnyRole("COURTIER", "DELEGUE")
                        .requestMatchers(HttpMethod.POST, "/taxis", "/chauffeurs").hasAnyRole("COURTIER", "DELEGUE")
                        // Modules 4 et 5 (Files d'attente, Arrivées, Départs, Demandes )
                        .requestMatchers(HttpMethod.GET, "/files-attente", "/demandes").authenticated()
                        .requestMatchers("/arrivees/**", "/departs/**").hasRole("COURTIER")
                        .requestMatchers(HttpMethod.GET, "/demandes/nouvelle").hasRole("COURTIER")
                        .requestMatchers(HttpMethod.POST, "/demandes", "/demandes/*/annuler").hasRole("COURTIER")
                        .requestMatchers(HttpMethod.POST, "/demandes/transmission").hasAnyRole("COURTIER", "DELEGUE")
                        .requestMatchers(HttpMethod.POST, "/demandes/decision").hasAnyRole("DELEGUE", "RESPONSABLE_STATION")
                        .requestMatchers(HttpMethod.POST, "/demandes/*/reprendre").hasRole("DELEGUE")
                        .anyRequest().authenticated()
                )
                .formLogin(f -> f
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true)
                        .permitAll()
                )
                .logout(l -> l
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );
        return http.build();
    }
}