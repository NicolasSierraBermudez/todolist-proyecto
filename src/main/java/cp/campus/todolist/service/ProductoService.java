package cp.campus.todolist.service;

import cp.campus.todolist.dto.ProductoRequest;
import cp.campus.todolist.dto.ProductoResponse;
import cp.campus.todolist.entity.Categoria;
import cp.campus.todolist.entity.Producto;
import cp.campus.todolist.repository.CategoriaRepository;
import cp.campus.todolist.repository.DetallePedidoRepository;
import cp.campus.todolist.repository.ProductoRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@Service
@Validated
@Transactional(readOnly = true)
public class ProductoService {
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final DetallePedidoRepository detallePedidoRepository;

    public ProductoService(ProductoRepository productoRepository,
                           CategoriaRepository categoriaRepository,
                           DetallePedidoRepository detallePedidoRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.detallePedidoRepository = detallePedidoRepository;
    }

    @Transactional
    public ProductoResponse crear(@NotNull @Valid ProductoRequest request) {
        Categoria categoria = buscarCategoria(request.categoriaId());

        Producto producto = new Producto(
                request.nombre().strip(),
                normalizarPrecio(request.precio()),
                categoria
        );

        Producto guardado = productoRepository.save(producto);

        return toResponse(guardado);
    }

    @Transactional
    public Optional<ProductoResponse> actualizar(@NotNull @Positive Long id,
                                                 @NotNull @Valid ProductoRequest request) {
        return productoRepository.findById(id)
                .map(producto -> {
                    producto.actualizar(
                            request.nombre().strip(),
                            normalizarPrecio(request.precio()),
                            buscarCategoria(request.categoriaId())
                    );
                    return toResponse(producto);
                });
    }

    @Transactional
    public boolean eliminar(@NotNull @Positive Long id) {
        if (!productoRepository.existsById(id)) {
            return false;
        }

        if (detallePedidoRepository.existsByProducto_Id(id)) {
            throw new IllegalStateException(
                    "No se puede eliminar el producto porque forma parte de pedidos existentes");
        }

        productoRepository.deleteById(id);
        return true;
    }

    public List<ProductoResponse> listar() {
        return productoRepository
                .findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public Optional<ProductoResponse> buscarPorId(@NotNull @Positive Long id) {
        return productoRepository.findById(id).map(this::toResponse);
    }

    public List<ProductoResponse> listarPorCategoria(@NotNull @Positive Long categoriaId){
        return productoRepository
                .findByCategoria_Id(categoriaId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private Categoria buscarCategoria(Long categoriaId) {
        return categoriaRepository
                .findById(categoriaId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la categoria con el ID "
                        + categoriaId));
    }

    private BigDecimal normalizarPrecio(BigDecimal precio) {
        return precio.setScale(2, RoundingMode.UNNECESSARY);
    }

    private ProductoResponse toResponse(Producto producto){

        return new ProductoResponse(
                producto.getId(),
                producto.getNombre(),
                producto.getPrecio(),
                producto.getCategoria().getId(),
                producto.getCategoria().getNombre()
        );
    }
}
