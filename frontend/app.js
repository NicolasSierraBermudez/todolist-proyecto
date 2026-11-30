// =====================================================================
// CONFIGURACIÓN
// URL base de la API. Cámbiala si el backend corre en otro host/puerto.
// Recuerda agregar el origen de este frontend a CORS_ALLOWED_ORIGINS en el .env
// =====================================================================
const API_BASE_URL = "http://localhost:8080/api";

const TOKEN_KEY = "todolist_token";

// ---------------------------------------------------------------------
// Estado de la aplicación
// ---------------------------------------------------------------------
const estado = {
    categorias: [],
    productos: [],
    carrito: [] // { productoId, nombre, precio, cantidad }
};

const $ = (selector) => document.querySelector(selector);
const $$ = (selector) => document.querySelectorAll(selector);

// ---------------------------------------------------------------------
// Utilidades
// ---------------------------------------------------------------------
function escaparHtml(valor) {
    return String(valor ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");
}

function formatoMoneda(valor) {
    return "$" + Number(valor ?? 0).toFixed(2);
}

let temporizadorMensaje;
function mostrarMensaje(texto, tipo = "exito") {
    const caja = $("#mensaje");
    caja.textContent = texto;
    caja.className = `mensaje ${tipo}`;
    clearTimeout(temporizadorMensaje);
    temporizadorMensaje = setTimeout(() => caja.classList.add("oculto"), 4000);
}

// ---------------------------------------------------------------------
// Sesión / JWT
// ---------------------------------------------------------------------
function obtenerToken() {
    return localStorage.getItem(TOKEN_KEY);
}

function guardarToken(token) {
    localStorage.setItem(TOKEN_KEY, token);
}

function borrarToken() {
    localStorage.removeItem(TOKEN_KEY);
}

/** Decodifica el payload del JWT (sin verificar firma; la verifica el servidor). */
function leerPayload(token) {
    try {
        const base64 = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
        const json = decodeURIComponent(
            atob(base64).split("").map((c) => "%" + c.charCodeAt(0).toString(16).padStart(2, "0")).join("")
        );
        return JSON.parse(json);
    } catch {
        return null;
    }
}

function tokenValido(token) {
    const payload = token && leerPayload(token);
    return !!payload && (!payload.exp || payload.exp * 1000 > Date.now());
}

function esAdmin() {
    const payload = leerPayload(obtenerToken() || "");
    return !!payload && Array.isArray(payload.roles) && payload.roles.includes("ADMIN");
}

// ---------------------------------------------------------------------
// Cliente HTTP
// ---------------------------------------------------------------------
async function api(ruta, { method = "GET", body, auth = true } = {}) {
    const headers = { Accept: "application/json" };
    if (body !== undefined) headers["Content-Type"] = "application/json";
    if (auth && obtenerToken()) headers.Authorization = `Bearer ${obtenerToken()}`;

    let respuesta;
    try {
        respuesta = await fetch(API_BASE_URL + ruta, {
            method,
            headers,
            body: body !== undefined ? JSON.stringify(body) : undefined
        });
    } catch {
        throw new Error("No se pudo conectar con la API. ¿Está el backend en ejecución y el CORS configurado?");
    }

    if (respuesta.status === 401 && auth) {
        cerrarSesion();
        throw new Error("Tu sesión expiró o no es válida. Inicia sesión de nuevo.");
    }

    const texto = await respuesta.text();
    const datos = texto ? JSON.parse(texto) : null;

    if (!respuesta.ok) {
        throw new Error(mensajeDeError(respuesta.status, datos));
    }
    return datos;
}

/** Convierte un ProblemDetail del backend en un mensaje legible. */
function mensajeDeError(status, datos) {
    if (status === 403) return "No tienes permisos para realizar esta acción.";
    if (status === 404) return "El recurso solicitado no existe.";
    if (datos && datos.detail) return datos.detail;
    if (datos && datos.title) return datos.title;
    return `Error ${status} al comunicarse con la API.`;
}

// ---------------------------------------------------------------------
// Interfaz: mostrar/ocultar según sesión
// ---------------------------------------------------------------------
function actualizarInterfaz() {
    const logueado = tokenValido(obtenerToken());
    if (!logueado) borrarToken();

    $("#seccion-auth").classList.toggle("oculto", logueado);
    $("#nav").classList.toggle("oculto", !logueado);
    $("#sesion").classList.toggle("oculto", !logueado);

    $$(".seccion").forEach((s) => s.classList.add("oculto"));

    if (!logueado) return;

    const admin = esAdmin();
    $("#usuario-info").innerHTML =
        `Sesión iniciada <span class="badge ${admin ? "admin" : ""}">${admin ? "ADMIN" : "CLIENTE"}</span>`;
    $$(".solo-admin").forEach((el) => el.classList.toggle("oculto", !admin));
    $("#titulo-pedidos").textContent = admin ? "Todos los pedidos" : "Mis pedidos";

    const activa = $(".nav-btn.activo")?.dataset.seccion || "categorias";
    mostrarSeccion(activa);
}

function mostrarSeccion(nombre) {
    $$(".nav-btn").forEach((b) => b.classList.toggle("activo", b.dataset.seccion === nombre));
    $$(".seccion").forEach((s) => s.classList.toggle("oculto", s.id !== `seccion-${nombre}`));
    cargarSeccion(nombre);
}

async function cargarSeccion(nombre) {
    try {
        if (nombre === "categorias") {
            await cargarCategorias();
        } else if (nombre === "productos") {
            await cargarCategorias();
            await cargarProductos();
        } else if (nombre === "pedidos") {
            await cargarProductosParaPedido();
            await cargarPedidos();
        }
    } catch (error) {
        mostrarMensaje(error.message, "error");
    }
}

// ---------------------------------------------------------------------
// Autenticación
// ---------------------------------------------------------------------
async function iniciarSesion(email, password) {
    const datos = await api("/auth/login", { method: "POST", body: { email, password }, auth: false });
    guardarToken(datos.accessToken);
    mostrarMensaje("¡Bienvenido!");
    actualizarInterfaz();
}

function cerrarSesion() {
    borrarToken();
    estado.carrito = [];
    actualizarInterfaz();
}

$$(".tab").forEach((tab) =>
    tab.addEventListener("click", () => {
        $$(".tab").forEach((t) => t.classList.toggle("activo", t === tab));
        $("#form-login").classList.toggle("oculto", tab.dataset.tab !== "login");
        $("#form-registro").classList.toggle("oculto", tab.dataset.tab !== "registro");
    })
);

$("#form-login").addEventListener("submit", async (e) => {
    e.preventDefault();
    const f = e.target;
    try {
        await iniciarSesion(f.email.value.trim(), f.password.value);
        f.reset();
    } catch (error) {
        mostrarMensaje(error.message, "error");
    }
});

$("#form-registro").addEventListener("submit", async (e) => {
    e.preventDefault();
    const f = e.target;
    const datos = { nombre: f.nombre.value.trim(), email: f.email.value.trim(), password: f.password.value };
    try {
        await api("/auth/registro", { method: "POST", body: datos, auth: false });
        mostrarMensaje("Cuenta creada correctamente. Iniciando sesión...");
        await iniciarSesion(datos.email, datos.password);
        f.reset();
    } catch (error) {
        mostrarMensaje(error.message, "error");
    }
});

$("#btn-logout").addEventListener("click", () => {
    cerrarSesion();
    mostrarMensaje("Sesión cerrada.");
});

$$(".nav-btn").forEach((b) => b.addEventListener("click", () => mostrarSeccion(b.dataset.seccion)));
$$("[data-recargar]").forEach((b) => b.addEventListener("click", () => cargarSeccion(b.dataset.recargar)));

// ---------------------------------------------------------------------
// Categorías
// ---------------------------------------------------------------------
async function cargarCategorias() {
    estado.categorias = await api("/categorias");
    renderCategorias();
    renderSelectoresCategoria();
}

function renderCategorias() {
    const admin = esAdmin();
    const tbody = $("#tabla-categorias");
    if (estado.categorias.length === 0) {
        tbody.innerHTML = `<tr><td colspan="3" class="vacio">No hay categorías registradas.</td></tr>`;
        return;
    }
    tbody.innerHTML = estado.categorias.map((c) => `
        <tr>
            <td>${c.id}</td>
            <td>${escaparHtml(c.nombre)}</td>
            ${admin ? `<td class="acciones-celda">
                <button class="btn btn-secundario btn-sm" data-editar-categoria="${c.id}">Editar</button>
                <button class="btn btn-peligro btn-sm" data-eliminar-categoria="${c.id}">Eliminar</button>
            </td>` : ""}
        </tr>`).join("");
}

function renderSelectoresCategoria() {
    const opciones = estado.categorias
        .map((c) => `<option value="${c.id}">${escaparHtml(c.nombre)}</option>`).join("");

    const selectForm = $("#form-producto").categoriaId;
    const previo = selectForm.value;
    selectForm.innerHTML = `<option value="" disabled ${previo ? "" : "selected"}>Selecciona...</option>` + opciones;
    if (previo) selectForm.value = previo;

    const filtro = $("#filtro-categoria");
    const filtroPrevio = filtro.value;
    filtro.innerHTML = `<option value="">Todas</option>` + opciones;
    filtro.value = filtroPrevio;
}

function resetFormCategoria() {
    const f = $("#form-categoria");
    f.reset();
    f.entidadId.value = "";
    $('[data-cancelar="categoria"]').classList.add("oculto");
}

$("#form-categoria").addEventListener("submit", async (e) => {
    e.preventDefault();
    const f = e.target;
    const id = f.entidadId.value;
    try {
        await api(id ? `/categorias/${id}` : "/categorias", {
            method: id ? "PUT" : "POST",
            body: { nombre: f.nombre.value.trim() }
        });
        mostrarMensaje(id ? "Categoría actualizada." : "Categoría creada.");
        resetFormCategoria();
        await cargarCategorias();
    } catch (error) {
        mostrarMensaje(error.message, "error");
    }
});

$('[data-cancelar="categoria"]').addEventListener("click", resetFormCategoria);

$("#tabla-categorias").addEventListener("click", async (e) => {
    const editar = e.target.dataset.editarCategoria;
    const eliminar = e.target.dataset.eliminarCategoria;

    if (editar) {
        const c = estado.categorias.find((x) => String(x.id) === editar);
        const f = $("#form-categoria");
        f.entidadId.value = c.id;
        f.nombre.value = c.nombre;
        $('[data-cancelar="categoria"]').classList.remove("oculto");
        f.nombre.focus();
    }

    if (eliminar && confirm("¿Eliminar esta categoría?")) {
        try {
            await api(`/categorias/${eliminar}`, { method: "DELETE" });
            mostrarMensaje("Categoría eliminada.");
            await cargarCategorias();
        } catch (error) {
            mostrarMensaje(error.message, "error");
        }
    }
});

// ---------------------------------------------------------------------
// Productos
// ---------------------------------------------------------------------
async function cargarProductos() {
    const categoriaId = $("#filtro-categoria").value;
    estado.productos = await api(categoriaId ? `/productos/categoria/${categoriaId}` : "/productos");
    renderProductos();
}

function renderProductos() {
    const admin = esAdmin();
    const tbody = $("#tabla-productos");
    if (estado.productos.length === 0) {
        tbody.innerHTML = `<tr><td colspan="5" class="vacio">No hay productos registrados.</td></tr>`;
        return;
    }
    tbody.innerHTML = estado.productos.map((p) => `
        <tr>
            <td>${p.id}</td>
            <td>${escaparHtml(p.nombre)}</td>
            <td>${formatoMoneda(p.precio)}</td>
            <td>${escaparHtml(p.nombreCategoria)}</td>
            ${admin ? `<td class="acciones-celda">
                <button class="btn btn-secundario btn-sm" data-editar-producto="${p.id}">Editar</button>
                <button class="btn btn-peligro btn-sm" data-eliminar-producto="${p.id}">Eliminar</button>
            </td>` : ""}
        </tr>`).join("");
}

function resetFormProducto() {
    const f = $("#form-producto");
    f.reset();
    f.entidadId.value = "";
    $('[data-cancelar="producto"]').classList.add("oculto");
}

$("#filtro-categoria").addEventListener("change", () =>
    cargarProductos().catch((error) => mostrarMensaje(error.message, "error"))
);

$("#form-producto").addEventListener("submit", async (e) => {
    e.preventDefault();
    const f = e.target;
    const id = f.entidadId.value;
    const datos = {
        nombre: f.nombre.value.trim(),
        precio: Number(f.precio.value),
        categoriaId: Number(f.categoriaId.value)
    };
    try {
        await api(id ? `/productos/${id}` : "/productos", { method: id ? "PUT" : "POST", body: datos });
        mostrarMensaje(id ? "Producto actualizado." : "Producto creado.");
        resetFormProducto();
        await cargarProductos();
    } catch (error) {
        mostrarMensaje(error.message, "error");
    }
});

$('[data-cancelar="producto"]').addEventListener("click", resetFormProducto);

$("#tabla-productos").addEventListener("click", async (e) => {
    const editar = e.target.dataset.editarProducto;
    const eliminar = e.target.dataset.eliminarProducto;

    if (editar) {
        const p = estado.productos.find((x) => String(x.id) === editar);
        const f = $("#form-producto");
        f.entidadId.value = p.id;
        f.nombre.value = p.nombre;
        f.precio.value = Number(p.precio).toFixed(2);
        f.categoriaId.value = p.categoriaId;
        $('[data-cancelar="producto"]').classList.remove("oculto");
        f.nombre.focus();
    }

    if (eliminar && confirm("¿Eliminar este producto?")) {
        try {
            await api(`/productos/${eliminar}`, { method: "DELETE" });
            mostrarMensaje("Producto eliminado.");
            await cargarProductos();
        } catch (error) {
            mostrarMensaje(error.message, "error");
        }
    }
});

// ---------------------------------------------------------------------
// Pedidos
// ---------------------------------------------------------------------
async function cargarProductosParaPedido() {
    estado.productos = await api("/productos");
    $("#pedido-producto").innerHTML = estado.productos.length
        ? estado.productos.map((p) =>
            `<option value="${p.id}">${escaparHtml(p.nombre)} — ${formatoMoneda(p.precio)}</option>`).join("")
        : `<option value="" disabled selected>No hay productos disponibles</option>`;
    renderCarrito();
}

function renderCarrito() {
    const tbody = $("#tabla-carrito");
    if (estado.carrito.length === 0) {
        tbody.innerHTML = `<tr><td colspan="5" class="vacio">Agrega productos al pedido.</td></tr>`;
    } else {
        tbody.innerHTML = estado.carrito.map((l, i) => `
            <tr>
                <td>${escaparHtml(l.nombre)}</td>
                <td>${formatoMoneda(l.precio)}</td>
                <td>${l.cantidad}</td>
                <td>${formatoMoneda(l.precio * l.cantidad)}</td>
                <td><button type="button" class="btn btn-peligro btn-sm" data-quitar-linea="${i}">Quitar</button></td>
            </tr>`).join("");
    }
    const total = estado.carrito.reduce((suma, l) => suma + l.precio * l.cantidad, 0);
    $("#carrito-total").textContent = formatoMoneda(total);
}

$("#btn-agregar-linea").addEventListener("click", () => {
    const productoId = Number($("#pedido-producto").value);
    const cantidad = Number($("#pedido-cantidad").value);
    const producto = estado.productos.find((p) => p.id === productoId);

    if (!producto) return mostrarMensaje("Selecciona un producto.", "error");
    if (!Number.isInteger(cantidad) || cantidad < 1 || cantidad > 10000) {
        return mostrarMensaje("La cantidad debe ser un número entero entre 1 y 10000.", "error");
    }

    // El backend no permite productos repetidos: se suman cantidades.
    const existente = estado.carrito.find((l) => l.productoId === productoId);
    if (existente) {
        existente.cantidad = Math.min(existente.cantidad + cantidad, 10000);
    } else {
        estado.carrito.push({ productoId, nombre: producto.nombre, precio: Number(producto.precio), cantidad });
    }
    $("#pedido-cantidad").value = 1;
    renderCarrito();
});

$("#tabla-carrito").addEventListener("click", (e) => {
    const indice = e.target.dataset.quitarLinea;
    if (indice !== undefined) {
        estado.carrito.splice(Number(indice), 1);
        renderCarrito();
    }
});

$("#form-pedido").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (estado.carrito.length === 0) return mostrarMensaje("El pedido está vacío.", "error");

    const body = { detalles: estado.carrito.map((l) => ({ productoId: l.productoId, cantidad: l.cantidad })) };
    try {
        const pedido = await api("/pedidos", { method: "POST", body });
        mostrarMensaje(`Pedido #${pedido.id} creado. Total: ${formatoMoneda(pedido.total)}`);
        estado.carrito = [];
        renderCarrito();
        await cargarPedidos();
    } catch (error) {
        mostrarMensaje(error.message, "error");
    }
});

async function cargarPedidos() {
    const pedidos = await api(esAdmin() ? "/pedidos" : "/pedidos/mios");
    renderPedidos(pedidos);
}

function renderPedidos(pedidos) {
    const admin = esAdmin();
    const contenedor = $("#lista-pedidos");
    if (!pedidos || pedidos.length === 0) {
        contenedor.innerHTML = `<p class="vacio">No hay pedidos todavía.</p>`;
        return;
    }
    contenedor.innerHTML = pedidos.map((p) => `
        <article class="pedido">
            <div class="pedido-cabecera">
                <strong>Pedido #${p.id} · ${escaparHtml(p.cliente)}</strong>
                ${admin ? `<button class="btn btn-peligro btn-sm" data-eliminar-pedido="${p.id}">Eliminar</button>` : ""}
            </div>
            <table class="tabla">
                <thead><tr><th>Producto</th><th>Cantidad</th><th>Precio unitario</th><th>Importe</th></tr></thead>
                <tbody>
                    ${p.detalles.map((d) => `
                        <tr>
                            <td>${escaparHtml(d.productoNombre)}</td>
                            <td>${d.cantidad}</td>
                            <td>${formatoMoneda(d.precioUnitario)}</td>
                            <td>${formatoMoneda(d.importe)}</td>
                        </tr>`).join("")}
                </tbody>
            </table>
            <div class="pedido-totales">
                <span>Subtotal: <strong>${formatoMoneda(p.subtotal)}</strong></span>
                <span>Descuento: <strong>${formatoMoneda(p.descuento)}</strong></span>
                <span>Total: <strong>${formatoMoneda(p.total)}</strong></span>
            </div>
        </article>`).join("");
}

$("#lista-pedidos").addEventListener("click", async (e) => {
    const id = e.target.dataset.eliminarPedido;
    if (id && confirm(`¿Eliminar el pedido #${id}?`)) {
        try {
            await api(`/pedidos/${id}`, { method: "DELETE" });
            mostrarMensaje("Pedido eliminado.");
            await cargarPedidos();
        } catch (error) {
            mostrarMensaje(error.message, "error");
        }
    }
});

// ---------------------------------------------------------------------
// Inicio
// ---------------------------------------------------------------------
$("#api-url").textContent = API_BASE_URL;
$("#swagger-link").href = API_BASE_URL.replace(/\/api\/?$/, "") + "/swagger-ui.html";
actualizarInterfaz();
