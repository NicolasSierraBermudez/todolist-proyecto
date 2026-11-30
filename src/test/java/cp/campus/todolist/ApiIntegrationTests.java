package cp.campus.todolist;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTests {

    @Autowired
    private MockMvc mvc;

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.accessToken");
    }

    private long idDe(String json) {
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    @Test
    void documentacionOpenApiEsPublica() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("API de pedidos"));
    }

    @Test
    void flujoCompletoDeLaApi() throws Exception {
        // Sin token -> 401
        mvc.perform(get("/api/categorias")).andExpect(status().isUnauthorized());

        // Registro de cliente y login
        mvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Cliente\",\"email\":\"cliente@test.com\",\"password\":\"Cliente-12345\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("CLIENTE"));
        String cliente = login("cliente@test.com", "Cliente-12345");

        // Credenciales invalidas -> 401
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"cliente@test.com\",\"password\":\"incorrecta-123\"}"))
                .andExpect(status().isUnauthorized());

        // Admin creado por AdminInitializer
        String admin = login("admin@test.com", "AdminTest-12345");

        // Cliente no puede crear categorias -> 403
        mvc.perform(post("/api/categorias").header("Authorization", cliente)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"X\"}"))
                .andExpect(status().isForbidden());

        // CRUD de categorias
        String catJson = mvc.perform(post("/api/categorias").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Bebidas\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long categoriaId = idDe(catJson);

        mvc.perform(put("/api/categorias/" + categoriaId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Bebidas frias\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Bebidas frias"));
        mvc.perform(get("/api/categorias/" + categoriaId).header("Authorization", cliente))
                .andExpect(status().isOk());
        mvc.perform(get("/api/categorias/9999").header("Authorization", cliente))
                .andExpect(status().isNotFound());

        // CRUD de productos
        String prodJson = mvc.perform(post("/api/productos").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Agua\",\"precio\":2.50,\"categoriaId\":" + categoriaId + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long productoId = idDe(prodJson);

        mvc.perform(put("/api/productos/" + productoId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Agua mineral\",\"precio\":3.00,\"categoriaId\":" + categoriaId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Agua mineral"));
        mvc.perform(get("/api/productos/categoria/" + categoriaId).header("Authorization", cliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Categoria con productos no se puede borrar -> 409
        mvc.perform(delete("/api/categorias/" + categoriaId).header("Authorization", admin))
                .andExpect(status().isConflict());

        // Pedidos
        String pedJson = mvc.perform(post("/api/pedidos").header("Authorization", cliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"detalles\":[{\"productoId\":" + productoId + ",\"cantidad\":3}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(9.00))
                .andReturn().getResponse().getContentAsString();
        long pedidoId = idDe(pedJson);

        mvc.perform(get("/api/pedidos/mios").header("Authorization", cliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/pedidos/" + pedidoId).header("Authorization", cliente))
                .andExpect(status().isOk());
        mvc.perform(get("/api/pedidos").header("Authorization", cliente))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/pedidos").header("Authorization", admin))
                .andExpect(status().isOk());

        // Producto en pedidos no se puede borrar -> 409
        mvc.perform(delete("/api/productos/" + productoId).header("Authorization", admin))
                .andExpect(status().isConflict());

        // Borrados (ADMIN)
        mvc.perform(delete("/api/pedidos/" + pedidoId).header("Authorization", cliente))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/pedidos/" + pedidoId).header("Authorization", admin))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/productos/" + productoId).header("Authorization", admin))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/categorias/" + categoriaId).header("Authorization", admin))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/categorias/" + categoriaId).header("Authorization", admin))
                .andExpect(status().isNotFound());
    }
}
