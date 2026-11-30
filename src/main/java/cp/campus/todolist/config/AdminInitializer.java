package cp.campus.todolist.config;

import cp.campus.todolist.entity.Rol;
import cp.campus.todolist.entity.Usuario;
import cp.campus.todolist.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Crea un usuario ADMIN al iniciar la aplicacion cuando se configuran
 * las variables ADMIN_EMAIL y ADMIN_PASSWORD. El registro publico
 * siempre crea usuarios con rol CLIENTE, por lo que sin este paso no
 * existiria forma de obtener un token de administrador.
 */
@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);
    private static final int LONGITUD_MINIMA_PASSWORD = 12;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String nombre;
    private final String email;
    private final String password;

    public AdminInitializer(UsuarioRepository usuarioRepository,
                            PasswordEncoder passwordEncoder,
                            @Value("${app.admin.nombre:Administrador}") String nombre,
                            @Value("${app.admin.email:}") String email,
                            @Value("${app.admin.password:}") String password) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.nombre = nombre;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.info("ADMIN_EMAIL/ADMIN_PASSWORD no configurados: no se crea usuario administrador");
            return;
        }

        if (password.length() < LONGITUD_MINIMA_PASSWORD) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD debe tener al menos " + LONGITUD_MINIMA_PASSWORD + " caracteres");
        }

        String emailNormalizado = email.strip().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            log.info("El usuario administrador ya existe");
            return;
        }

        usuarioRepository.save(new Usuario(
                nombre.strip(),
                emailNormalizado,
                passwordEncoder.encode(password),
                Rol.ADMIN
        ));
        log.info("Usuario administrador inicial creado");
    }
}
