package cp.campus.todolist.service;

import cp.campus.todolist.dto.LoginRequest;
import cp.campus.todolist.dto.RegistroRequest;
import cp.campus.todolist.dto.TokenResponse;
import cp.campus.todolist.dto.UsuarioResponse;
import cp.campus.todolist.entity.Usuario;
import cp.campus.todolist.repository.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@Validated
@Transactional(readOnly = true)
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String hashSimulado;

    public AuthService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.hashSimulado = passwordEncoder.encode(
                "Clave-simulada-para-comparacion"
        );
    }

    @Transactional
    public UsuarioResponse registrar(
            @NotNull @Valid RegistroRequest request
    ) {
        validarLongitudPassword(request.password());
        String email = normalizarEmail(request.email());

        if (usuarioRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "No es posible registrar ese correo"
            );
        }

        Usuario usuario = new Usuario(
                request.nombre().strip(),
                email,
                passwordEncoder.encode(request.password())
        );

        Usuario guardado = usuarioRepository.save(usuario);

        return new UsuarioResponse(
                guardado.getId(),
                guardado.getNombre(),
                guardado.getEmail(),
                guardado.getRol().name()
        );
    }

    public TokenResponse login(
            @NotNull @Valid LoginRequest request
    ) {
        validarLongitudPassword(request.password());

        Usuario usuario = usuarioRepository
                .findByEmail(normalizarEmail(request.email()))
                .orElse(null);

        String hash = usuario == null
                ? hashSimulado
                : usuario.getPasswordHash();

        boolean coincide = passwordEncoder.matches(
                request.password(),
                hash
        );

        if (usuario == null || !coincide) {
            throw new BadCredentialsException(
                    "Credenciales inválidas"
            );
        }

        return jwtService.generar(usuario);
    }

    private String normalizarEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private void validarLongitudPassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "La contraseña supera el máximo de 72 bytes"
            );
        }
    }
}
