package cp.campus.todolist.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record PedidoRequest(
        @NotEmpty
        @Size(max = 100)
        List<@NotNull @Valid DetallePedidoRequest> detalles
) {
}