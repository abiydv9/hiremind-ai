package io.hiremind;

import java.time.Instant;
import java.util.List;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Configuration
class Access {
    @Bean
    SecretKey key() throws Exception {
        var generator = KeyGenerator.getInstance("HmacSHA256");
        generator.init(256);
        return generator.generateKey();
    }

    @Bean JwtEncoder encoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean JwtDecoder decoder(SecretKey key) {
        return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean AuthenticationManager manager(@Value("${app.admin}") String admin,
                                        @Value("${app.reader}") String reader) {
        if (admin.length()<12 || reader.length()<12 || admin.equals(reader))
            throw new IllegalArgumentException("Use two different passwords of at least 12 characters");
        var hash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
        var users = new InMemoryUserDetailsManager(
            User.withUsername("admin").password(hash.encode(admin)).authorities("read","write").build(),
            User.withUsername("reader").password(hash.encode(reader)).authorities("read").build());
        var provider = new org.springframework.security.authentication.dao.DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(hash);
        return new ProviderManager(provider);
    }

    @Bean org.springframework.security.web.SecurityFilterChain chain(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/login","/swagger-ui/**","/swagger-ui.html","/v3/api-docs/**","/error").permitAll()
                .requestMatchers(HttpMethod.GET,"/api/**").hasAuthority("SCOPE_read")
                .anyRequest().hasAuthority("SCOPE_write"))
            .oauth2ResourceServer(o -> o.jwt(j -> {})).build();
    }
}

@RestController
class Login {
    record Credentials(String username, String password) {}
    record Token(String token) {}
    private final AuthenticationManager manager;
    private final JwtEncoder encoder;

    Login(AuthenticationManager manager, JwtEncoder encoder) {
        this.manager = manager;
        this.encoder = encoder;
    }

    @PostMapping("/api/login")
    Token login(@RequestBody Credentials input) {
        try {
            var user = manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                input.username(), input.password()));
            Instant now = Instant.now();
            var claims = JwtClaimsSet.builder().subject(user.getName()).issuedAt(now)
                .expiresAt(now.plusSeconds(1800))
                .claim("scope", user.getAuthorities().stream().map(a -> a.getAuthority()).toList()).build();
            var header = JwsHeader.with(MacAlgorithm.HS256).build();
            return new Token(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue());
        } catch (AuthenticationException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }
}
