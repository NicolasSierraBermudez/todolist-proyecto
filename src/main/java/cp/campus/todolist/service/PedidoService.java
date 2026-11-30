package cp.campus.todolist.service;

import cp.campus.todolist.dto.DetallePedidoRequest;
import cp.campus.todolist.dto.DetallePedidoResponse;
import cp.campus.todolist.dto.PedidoRequest;
import cp.campus.todolist.dto.PedidoResponse;
import cp.campus.todolist.entity.DetallePedido;
import cp.campus.todolist.entity.Pedido;
import cp.campus.todolist.entity.Producto;
import cp.campus.todolist.entity.Usuario;
import cp.campus.todolist.repository.PedidoRepository;
import cp.campus.todolist.repository.ProductoRepository;
import cp.campus.todolist.repository.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Validated
@Transactional(readOnly = true)
public class PedidoService {

    private static final BigDecimal TASA_DESCUENTO_VIP =
            new BigDecimal("0.10");

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public PedidoService(
            PedidoRepository pedidoRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')")
    public PedidoResponse crear(
            @NotNull @Valid PedidoRequest request
    ) {
        Usuario usuario = usuarioActual();
        Pedido pedido = new Pedido(usuario);
        Set<Long> productosIncluidos = new HashSet<>();

        for (DetallePedidoRequest detalle : request.detalles()) {
            if (!productosIncluidos.add(detalle.productoId())) {
                throw new IllegalArgumentException(
                        "El producto está repetido: "
                                + detalle.productoId()
                );
            }

            Producto producto = productoRepository
                    .findById(detalle.productoId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No existe el producto con ID "
                                    + detalle.productoId()
                    ));

            pedido.agregarDetalle(
                    producto,
                    detalle.cantidad()
            );
        }

        BigDecimal tasa = usuario.isVip()
                ? TASA_DESCUENTO_VIP
                : BigDecimal.ZERO;

        pedido.calcularTotales(tasa);

        Pedido guardado = pedidoRepository.save(pedido);

        return toResponse(guardado);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<PedidoResponse> listar() {
        return pedidoRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')")
    public Optional<PedidoResponse> buscarPorId(
            @NotNull @Positive Long id
    ) {
        Usuario usuario = usuarioActual();

        if (esAdmin()) {
            return pedidoRepository.findById(id)
                    .map(this::toResponse);
        }

        return pedidoRepository
                .findByIdAndUsuario_Id(id, usuario.getId())
                .map(this::toResponse);
    }

    @PreAuthorize("hasAnyRole('CLIENTE', 'ADMIN')")
    public List<PedidoResponse> listarMios() {
        Usuario usuario = usuarioActual();

        return pedidoRepository.findByUsuario_Id(usuario.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public boolean eliminar(@NotNull @Positive Long id) {
        if (!pedidoRepository.existsById(id)) {
            return false;
        }
        pedidoRepository.deleteById(id);
        return true;
    }

    private PedidoResponse toResponse(Pedido pedido) {
        List<DetallePedidoResponse> detalles =
                pedido.getDetalles()
                        .stream()
                        .map(this::toDetalleResponse)
                        .toList();

        return new PedidoResponse(
                pedido.getId(),
                pedido.getCliente(),
                pedido.getSubtotal(),
                pedido.getDescuento(),
                pedido.getTotal(),
                detalles
        );
    }

    private DetallePedidoResponse toDetalleResponse(
            DetallePedido detalle
    ) {
        return new DetallePedidoResponse(
                detalle.getId(),
                detalle.getProducto().getId(),
                detalle.getProducto().getNombre(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.calcularImporte()
        );
    }

    private Usuario usuarioActual() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new BadCredentialsException(
                    "Autenticación requerida"
            );
        }

        Long usuarioId;
        try {
            usuarioId = Long.valueOf(authentication.getName());
        } catch (NumberFormatException exception) {
            throw new BadCredentialsException(
                    "Identidad inválida"
            );
        }

        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BadCredentialsException(
                        "Usuario no disponible"
                ));
    }

    private boolean esAdmin() {
        return SecurityContextHolder.getContext()
                .getAuthentication()
                .getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN")
                );
    }
}