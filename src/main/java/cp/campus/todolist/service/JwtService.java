package cp.campus.todolist.service;

import com.nimbusds.jwt.JWTClaimsSet;
import cp.campus.todolist.dto.TokenResponse;
import cp.campus.todolist.entity.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {
    private final JwtEncoder encoder;
    private final String issuer;
    private final String audience;
    private final long ttlSeconds;

    public JwtService(JwtEncoder encoder,
                      @Value("${app.jwt.issuer}") String issuer,
                      @Value("${app.jwt.audience}") String audience,
                      @Value("${app.jwt.ttl-seconds}") long ttlSeconds) {
        if(ttlSeconds <= 0 || ttlSeconds > 3600){
            throw new IllegalArgumentException(
                    "La duracion JWT debe estar entr 1 y 3600 segundos");
        }
        this.encoder = encoder;
        this.issuer = issuer;
        this.audience = audience;
        this.ttlSeconds = ttlSeconds;
    }

    public TokenResponse generar(Usuario usuario){
        Instant ahora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .audience(List.of(audience))
                .subject(usuario.getId().toString())
                .issuedAt(ahora)
                .expiresAt(ahora.plusSeconds(ttlSeconds))
                .id(UUID.randomUUID().toString())
                .claim(
                        "roles",
                        List.of(usuario.getRol().name())
                ).build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = encoder.encode(JwtEncoderParameters.from(header,claims))
                .getTokenValue();

        return new TokenResponse(
                token,
                "Bearer",
                ttlSeconds
        );
    }


}
