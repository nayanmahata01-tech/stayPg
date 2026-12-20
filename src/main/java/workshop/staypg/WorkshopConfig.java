package workshop.staypg;

import org.springframework.context.annotation.*;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class WorkshopConfig {
    @Bean
    UserDetailsService users() {
        String password = "{bcrypt}" + new BCryptPasswordEncoder().encode("Workshop123!");
        return new InMemoryUserDetailsManager(
                User.withUsername("owner").password(password).roles("OWNER").build(),
                User.withUsername("resident2").password(password).roles("RESIDENT").build(),
                User.withUsername("resident").password(password).roles("RESIDENT").build());
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/webjars/**", "/error").permitAll()
                .requestMatchers("/owner/**").hasRole("OWNER")
                .requestMatchers("/resident/**").hasRole("RESIDENT")
                .anyRequest().authenticated())
                .formLogin(Customizer.withDefaults()).build();
    }
}
