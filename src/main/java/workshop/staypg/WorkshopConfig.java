package workshop.staypg;

import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class WorkshopConfig {
    @Bean
    BCryptPasswordEncoder encoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService users(AccountRepository accounts) {
        return username -> accounts.findByUsername(username)
                .map(a -> User.withUsername(a.username).password(a.passwordHash).roles(a.role.name()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
    }

    @Bean
    org.springframework.boot.ApplicationRunner demoAccounts(AccountRepository accounts, BCryptPasswordEncoder encoder) {
        return args -> {
            for (String name : java.util.List.of("owner", "resident", "resident2")) {
                if (accounts.findByUsername(name).isEmpty())
                    accounts.save(new Account(name, encoder.encode("Workshop123!"),
                            name.equals("owner") ? Account.Role.OWNER : Account.Role.RESIDENT));
            }
        };
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/webjars/**", "/error", "/signup", "/login").permitAll()
                .requestMatchers("/owner/**").hasRole("OWNER")
                .requestMatchers("/resident/**").hasRole("RESIDENT")
                .anyRequest().authenticated())
                .formLogin(login -> login.loginPage("/login").permitAll()).build();
    }
}
