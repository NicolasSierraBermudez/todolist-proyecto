package cp.campus.todolist.repository;

import cp.campus.todolist.entity.DetallePedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Long> {

    boolean existsByProducto_Id(Long productoId);
}
