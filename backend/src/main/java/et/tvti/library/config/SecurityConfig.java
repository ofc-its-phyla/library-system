package et.tvti.library.config;

import et.tvti.library.security.JwtFilter;
import et.tvti.library.security.JwtProperties;
import et.tvti.library.security.JwtService;
import et.tvti.library.security.RestAuthHandlers;
import et.tvti.library.user.UserRepository;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Stateless JWT security. Only public, auth and docs paths are open; everything else needs a login,
 * and each controller method narrows the role with @PreAuthorize.
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

  private static final String[] OPEN_PATHS = {
    "/api/public/**",
    "/api/auth/login",
    "/api/auth/refresh",
    "/api/auth/logout",
    "/ws/**",
    "/swagger-ui.html",
    "/swagger-ui/**",
    "/v3/api-docs/**",
    "/error"
  };

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      JwtService jwtService,
      UserRepository users,
      Clock clock,
      RestAuthHandlers handlers)
      throws Exception {
    http
        // No cookies authorize API calls (bearer token only); the refresh cookie is
        // SameSite=Strict.
        .csrf(AbstractHttpConfigurer::disable)
        .cors(Customizer.withDefaults())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .formLogin(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .logout(AbstractHttpConfigurer::disable)
        .authorizeHttpRequests(
            a -> a.requestMatchers(OPEN_PATHS).permitAll().anyRequest().authenticated())
        .exceptionHandling(e ->
            e.authenticationEntryPoint(handlers.entryPoint())
                .accessDeniedHandler(handlers.accessDeniedHandler()))
        .addFilterBefore(
            new JwtFilter(jwtService, users, clock), UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
  }

  /** Stops Spring Boot from creating a default in-memory user; we only use JWT. */
  @Bean
  UserDetailsService userDetailsService() {
    return username -> {
      throw new UsernameNotFoundException("Login is handled by /api/auth/login");
    };
  }
}
