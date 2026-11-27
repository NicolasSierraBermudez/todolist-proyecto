package cp.campus.todolist.dto;

public record UsuarioResponse(
        Long id,
        String nombre,
        String email,
        String rol
) {
}
