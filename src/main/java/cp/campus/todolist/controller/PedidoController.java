package cp.campus.todolist.controller;

import cp.campus.todolist.dto.PedidoRequest;
import cp.campus.todolist.dto.PedidoResponse;
import cp.campus.todolist.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
@Tag(
        name = "Pedidos",
        description = "Creación y consulta de pedidos con sus detalles"
)
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(
            PedidoService pedidoService
    ) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    @Operation(
            summary = "Crear un pedido",
            description = """
                    Recibe productos y cantidades.
                    El servidor obtiene los precios del catálogo
                    y calcula subtotal, descuento y total.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Recurso creado"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos inválidos",
                    content = @Content
            )
    })
    public ResponseEntity<PedidoResponse> crear(
            @Valid @RequestBody PedidoRequest request
    ) {
        PedidoResponse pedido = pedidoService.crear(request);
        URI ubicacion = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(pedido.id())
                .toUri();
        return ResponseEntity.created(ubicacion)
                .body(pedido);
    }

    @GetMapping
    @Operation(summary = "Listar pedidos con sus detalles")
    public ResponseEntity<List<PedidoResponse>> listar() {
        return ResponseEntity.ok(
                pedidoService.listar()
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar un pedido por ID")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Recurso encontrado"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "ID inválido",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Recurso inexistente",
                    content = @Content
            )
    })
    public ResponseEntity<PedidoResponse> buscarPorId(
            @PathVariable("id") @Positive Long id
    ) {
        return pedidoService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build()
                );
    }

    @GetMapping("/mios")
    @Operation(summary = "Consultar mis pedidos")
    public ResponseEntity<List<PedidoResponse>> listarMios() {
        return ResponseEntity.ok(
                pedidoService.listarMios()
        );
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un pedido (solo ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Recurso eliminado"),
            @ApiResponse(responseCode = "404", description = "Recurso inexistente", content = @Content)
    })
    public ResponseEntity<Void> eliminar(
            @PathVariable("id") @Positive Long id
    ) {
        return pedidoService.eliminar(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}