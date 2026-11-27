package cp.campus.todolist.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "pedidos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String cliente;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal descuento;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal total;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @OneToMany(
            mappedBy = "pedido",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<DetallePedido> detalles = new ArrayList<>();

    public Pedido(Usuario usuario) {
        if (usuario == null) {
            throw new IllegalArgumentException(
                    "El usuario del pedido es obligatorio"
            );
        }
        this.usuario = usuario;
        this.cliente = usuario.getNombre();
        this.subtotal = new BigDecimal("0.00");
        this.descuento = new BigDecimal("0.00");
        this.total = new BigDecimal("0.00");
    }

    public List<DetallePedido> getDetalles() {
        return Collections.unmodifiableList(detalles);
    }

    public void agregarDetalle(
            Producto producto,
            int cantidad
    ) {
        DetallePedido detalle = new DetallePedido(
                this,
                producto,
                cantidad
        );
        detalles.add(detalle);
    }

    public void calcularTotales(BigDecimal tasaDescuento) {
        if (detalles.isEmpty()) {
            throw new IllegalStateException(
                    "El pedido debe tener al menos un detalle"
            );
        }

        if (tasaDescuento == null
                || tasaDescuento.signum() < 0
                || tasaDescuento.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException(
                    "La tasa de descuento debe estar entre 0 y 1"
            );
        }

        subtotal = detalles.stream()
                .map(DetallePedido::calcularImporte)
                .reduce(
                        new BigDecimal("0.00"),
                        BigDecimal::add
                )
                .setScale(2, RoundingMode.UNNECESSARY);

        descuento = subtotal.multiply(tasaDescuento)
                .setScale(2, RoundingMode.HALF_UP);

        total = subtotal.subtract(descuento);
    }
}