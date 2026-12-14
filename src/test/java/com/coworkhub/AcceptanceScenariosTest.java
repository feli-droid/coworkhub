package com.coworkhub;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.empty;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Los 14 escenarios de aceptación contra la API completa (seguridad + MySQL + import.sql).
 * Los métodos @Transactional deshacen sus cambios al terminar.
 */
@SpringBootTest
class AcceptanceScenariosTest {

    private static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private static final RelojMovible RELOJ = new RelojMovible(ZONA);

    private static final String ADMIN = "admin";
    private static final String RECEPCION = "recepcion";
    private static final String ANA = "ana";
    private static final Map<String, String> CLAVES = Map.of(
            ADMIN, "admin123", RECEPCION, "recepcion123", ANA, "ana123");

    // Datos de import.sql
    private static final long SALA_ANDES = 1;        // Sede Centro, tiene reservas futuras
    private static final long SALA_CARIBE = 2;       // Sede Centro (07:00-21:00), capacidad 4
    private static final long SALA_PACIFICO = 4;     // Sede Norte (08:00-20:00), capacidad 12
    private static final long MARIA = 3;             // plan Empresarial
    private static final long SOFIA = 5;             // plan Profesional
    private static final long RESERVA_DE_LUIS = 8;   // PENDING
    private static final long RESERVA_DE_ANA = 7;    // CONFIRMED
    private static final long RESERVA_CANCELADA = 13;

    /** Reemplaza el Clock del negocio (@Primary) por uno que se puede mover. */
    @TestBean(name = "clock")
    Clock clock;

    static Clock clock() {
        return RELOJ;
    }

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;
    private LocalDate dia;
    private final Map<String, String> tokens = new HashMap<>();

    @BeforeEach
    void setUp() {
        RELOJ.fijar(Instant.now());
        mvc = nuevoMockMvc();
        dia = LocalDate.now(ZONA).plusDays(20);
    }

    // ---------- Reservas (RN-01 a RN-07) ----------

    @Test
    @Transactional
    @DisplayName("1. Reservar una sala libre con 2 servicios: 201 con el costo calculado")
    void escenario01() throws Exception {
        MvcResult r = crear(RECEPCION, reserva(SALA_CARIBE, MARIA, hora(9), hora(10), 3,
                "[{\"servicioId\":1,\"cantidad\":3},{\"servicioId\":3,\"cantidad\":1}]"))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.estado").value("PENDING"))
                .andExpect(jsonPath("$.servicios", hasSize(2)))
                .andReturn();

        String json = texto(r);
        assertThat(decimal(json, "$.costoServicios")).isEqualByComparingTo("23000");   // 3 x 5000 + 1 x 8000
        assertThat(decimal(json, "$.costoTotal"))
                .isEqualByComparingTo(decimal(json, "$.costoSala").add(decimal(json, "$.costoServicios")));
    }

    @Test
    @Transactional
    @DisplayName("2. Reservar en un horario que se cruza con otra reserva: 409 RN-01")
    void escenario02() throws Exception {
        crear(RECEPCION, reserva(SALA_CARIBE, MARIA, hora(9), hora(10), 2, "[]"))
                .andExpect(status().isCreated());

        crear(RECEPCION, reserva(SALA_CARIBE, SOFIA, LocalTime.of(9, 30), LocalTime.of(10, 30), 2, "[]"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-01"));
    }

    @Test
    @Transactional
    @DisplayName("3. Reservar de 10:00 a 11:00 cuando otra va de 09:00 a 10:00: 201")
    void escenario03() throws Exception {
        crear(RECEPCION, reserva(SALA_CARIBE, MARIA, hora(9), hora(10), 2, "[]"))
                .andExpect(status().isCreated());

        crear(RECEPCION, reserva(SALA_CARIBE, SOFIA, hora(10), hora(11), 2, "[]"))
                .andExpect(status().isCreated());
    }

    @Test
    @Transactional
    @DisplayName("4. Reservar 45 min, o fuera del horario de la sede: 409")
    void escenario04() throws Exception {
        crear(RECEPCION, reserva(SALA_CARIBE, MARIA, hora(12), LocalTime.of(12, 45), 2, "[]"))
                .andExpect(status().isConflict());

        // Sede Centro abre a las 07:00
        crear(RECEPCION, reserva(SALA_CARIBE, MARIA, hora(6), hora(8), 2, "[]"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-03"));
    }

    // ---------- Cancelación (RN-08) con el reloj fijo ----------

    @Test
    @Transactional
    @DisplayName("5. Cancelar con 30 h de anticipación: 200, cargo 0")
    void escenario05() throws Exception {
        Objetivo reserva = reservaConfirmadaFutura();
        RELOJ.fijar(reserva.inicio().minusHours(30));

        MvcResult r = cancelar(RECEPCION, reserva.id())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELLED"))
                .andReturn();

        assertThat(decimal(texto(r), "$.cargoCancelacion")).isEqualByComparingTo("0");
    }

    @Test
    @Transactional
    @DisplayName("6. Cancelar con 5 h de anticipación: 200, cargo del 50 %")
    void escenario06() throws Exception {
        // Miembro nuevo con plan Básico: 10 h incluidas, sin descuento
        MvcResult m = mvc.perform(post("/api/miembros")
                        .header(HttpHeaders.AUTHORIZATION, bearer(RECEPCION))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"documento": "9990001112", "nombreCompleto": "Prueba Cancelación",
                                 "email": "prueba.cancelacion@correo.com", "planId": 1,
                                 "usuario": "prueba6", "contrasena": "prueba123"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long miembro = ((Number) JsonPath.read(texto(m), "$.id")).longValue();

        // Mes sin reservas: 8 h incluidas; en la segunda se excede 2 h -> 2 x 40.000 = 80.000
        LocalDate otroMes = LocalDate.now(ZONA).plusMonths(2).withDayOfMonth(10);
        crear(RECEPCION, reservaEn(otroMes, SALA_CARIBE, miembro, hora(8), hora(16)))
                .andExpect(status().isCreated());
        MvcResult r = crear(RECEPCION, reservaEn(otroMes, SALA_CARIBE, miembro, hora(16), hora(20)))
                .andExpect(status().isCreated())
                .andReturn();
        assertThat(decimal(texto(r), "$.costoSala")).isEqualByComparingTo("80000");

        long id = ((Number) JsonPath.read(texto(r), "$.id")).longValue();
        RELOJ.fijar(otroMes.atTime(16, 0).minusHours(5));

        MvcResult c = cancelar(RECEPCION, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELLED"))
                .andReturn();
        assertThat(decimal(texto(c), "$.cargoCancelacion")).isEqualByComparingTo("40000");
    }

    @Test
    @Transactional
    @DisplayName("7. Cancelar con 1 h de anticipación: 409")
    void escenario07() throws Exception {
        Objetivo reserva = reservaConfirmadaFutura();
        RELOJ.fijar(reserva.inicio().minusHours(1));

        cancelar(RECEPCION, reserva.id())
                .andExpect(status().isConflict());
    }

    // ---------- Estados (RN-09) ----------

    @Test
    @Transactional
    @DisplayName("8. Confirmar una reserva cancelada: 409")
    void escenario08() throws Exception {
        mvc.perform(post("/api/reservas/{id}/confirmar", RESERVA_CANCELADA).header(HttpHeaders.AUTHORIZATION, bearer(RECEPCION)))
                .andExpect(status().isConflict());
    }

    // ---------- Seguridad ----------

    @Test
    @DisplayName("9. Un miembro consulta la reserva de otro: 403")
    void escenario09() throws Exception {
        mvc.perform(get("/api/reservas/{id}", RESERVA_DE_LUIS).header(HttpHeaders.AUTHORIZATION, bearer(ANA)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));

        mvc.perform(get("/api/reservas/{id}", RESERVA_DE_ANA).header(HttpHeaders.AUTHORIZATION, bearer(ANA)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("10. Llamar a un endpoint protegido sin token, o con un token alterado: 401")
    void escenario10() throws Exception {
        mvc.perform(get("/api/reservas/{id}", RESERVA_DE_ANA))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));

        String token = token(ANA);
        int i = token.indexOf('.') + 5;
        String alterado = token.substring(0, i) + (token.charAt(i) == 'A' ? 'B' : 'A') + token.substring(i + 1);

        mvc.perform(get("/api/reservas/{id}", RESERVA_DE_ANA).header(HttpHeaders.AUTHORIZATION, "Bearer " + alterado))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Catálogos (RN-12 y validación) ----------

    @Test
    @Transactional
    @DisplayName("11. Eliminar una sala con reservas futuras: 409")
    void escenario11() throws Exception {
        mvc.perform(delete("/api/salas/{id}", SALA_ANDES).header(HttpHeaders.AUTHORIZATION, bearer(ADMIN)))
                .andExpect(status().isConflict());
    }

    @Test
    @Transactional
    @DisplayName("12. Crear una sede sin nombre: 400")
    void escenario12() throws Exception {
        mvc.perform(post("/api/sedes")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ciudad\":\"Cali\",\"direccion\":\"Calle 5 # 10-20\",\"horaApertura\":\"08:00\",\"horaCierre\":\"18:00\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"));
    }

    // ---------- Concurrencia (RN-01) ----------

    @Test
    @DisplayName("13. Dos solicitudes simultáneas para la misma sala y horario: una 201 y la otra 409")
    void escenario13() throws Exception {
        String autorizacion = bearer(RECEPCION);
        String cuerpo = reserva(SALA_PACIFICO, SOFIA, hora(9), hora(10), 2, "[]");
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService hilos = Executors.newFixedThreadPool(2);

        List<Future<MvcResult>> pendientes = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            MockMvc cliente = nuevoMockMvc();
            pendientes.add(hilos.submit(() -> {
                salida.await();   // las dos salen al mismo tiempo
                return cliente.perform(post("/api/reservas")
                        .header(HttpHeaders.AUTHORIZATION, autorizacion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo)).andReturn();
            }));
        }
        salida.countDown();

        List<MvcResult> resultados = new ArrayList<>();
        for (Future<MvcResult> f : pendientes) {
            resultados.add(f.get(30, TimeUnit.SECONDS));
        }
        hilos.shutdown();

        List<Integer> estados = resultados.stream().map(r -> r.getResponse().getStatus()).sorted().toList();
        assertThat(estados).containsExactly(201, 409);

        // Esta prueba sí guarda en la base: se cancela la reserva creada (sin cargo, faltan más de 24 h)
        MvcResult creada = resultados.stream().filter(r -> r.getResponse().getStatus() == 201).findFirst().orElseThrow();
        long id = ((Number) JsonPath.read(texto(creada), "$.id")).longValue();
        cancelar(RECEPCION, id).andExpect(status().isOk());
    }

    // ---------- Miembros ----------

    @Test
    @DisplayName("14. Listar miembros con ?estado=SUSPENDED: 200 solo con los suspendidos")
    void escenario14() throws Exception {
        mvc.perform(get("/api/miembros").param("estado", "SUSPENDED").header(HttpHeaders.AUTHORIZATION, bearer(RECEPCION)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())))
                .andExpect(jsonPath("$[*].estado", everyItem(is("SUSPENDED"))))
                .andExpect(jsonPath("$[*].nombreCompleto", hasItem("Carlos Díaz")));
    }

    // ---------- Utilidades ----------

    private MockMvc nuevoMockMvc() {
        return MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private String token(String usuario) throws Exception {
        if (!tokens.containsKey(usuario)) {
            MvcResult r = mvc.perform(post("/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"usuario\":\"%s\",\"contrasena\":\"%s\"}".formatted(usuario, CLAVES.get(usuario))))
                    .andExpect(status().isOk())
                    .andReturn();
            tokens.put(usuario, JsonPath.read(texto(r), "$.token"));
        }
        return tokens.get(usuario);
    }

    private String bearer(String usuario) throws Exception {
        return "Bearer " + token(usuario);
    }

    private LocalTime hora(int h) {
        return LocalTime.of(h, 0);
    }

    private String reserva(long salaId, long miembroId, LocalTime desde, LocalTime hasta, int asistentes, String servicios) {
        return """
                {"salaId": %d, "miembroId": %d, "inicio": "%s", "fin": "%s", "asistentes": %d, "servicios": %s}
                """.formatted(salaId, miembroId, dia.atTime(desde), dia.atTime(hasta), asistentes, servicios);
    }

    private String reservaEn(LocalDate fecha, long salaId, long miembroId, LocalTime desde, LocalTime hasta) {
        return """
                {"salaId": %d, "miembroId": %d, "inicio": "%s", "fin": "%s", "asistentes": 2, "servicios": []}
                """.formatted(salaId, miembroId, fecha.atTime(desde), fecha.atTime(hasta));
    }

    private ResultActions crear(String usuario, String cuerpo) throws Exception {
        return mvc.perform(post("/api/reservas")
                .header(HttpHeaders.AUTHORIZATION, bearer(usuario))
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo));
    }

    private ResultActions cancelar(String usuario, long id) throws Exception {
        return mvc.perform(post("/api/reservas/{id}/cancelar", id).header(HttpHeaders.AUTHORIZATION, bearer(usuario)));
    }

    /** Una reserva CONFIRMED futura de import.sql (escenarios 5 y 7). */
    private Objetivo reservaConfirmadaFutura() throws Exception {
        MvcResult r = mvc.perform(get("/api/reservas").param("estado", "CONFIRMED")
                        .header(HttpHeaders.AUTHORIZATION, bearer(RECEPCION)))
                .andExpect(status().isOk())
                .andReturn();

        List<Map<String, Object>> reservas = JsonPath.read(texto(r), "$");
        LocalDateTime ahora = LocalDateTime.now(ZONA);
        return reservas.stream()
                .map(m -> new Objetivo(
                        ((Number) m.get("id")).longValue(),
                        LocalDateTime.parse(m.get("inicio").toString()),
                        new BigDecimal(m.get("costoSala").toString())))
                .filter(o -> o.inicio().isAfter(ahora))
                .max(Comparator.comparing(Objetivo::costoSala))
                .orElseThrow(() -> new IllegalStateException("import.sql no tiene reservas CONFIRMED futuras"));
    }

    private static String texto(MvcResult r) throws Exception {
        return r.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static BigDecimal decimal(String json, String ruta) {
        Object valor = JsonPath.read(json, ruta);
        return valor == null ? BigDecimal.ZERO : new BigDecimal(valor.toString());
    }

    private record Objetivo(long id, LocalDateTime inicio, BigDecimal costoSala) {
    }

    /** Reloj que la prueba puede mover para simular "ahora". */
    static final class RelojMovible extends Clock {

        private final ZoneId zona;
        private volatile Instant instante = Instant.now();

        RelojMovible(ZoneId zona) {
            this.zona = zona;
        }

        void fijar(Instant nuevo) {
            this.instante = nuevo;
        }

        void fijar(LocalDateTime horaLocal) {
            this.instante = horaLocal.atZone(zona).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return zona;
        }

        @Override
        public Clock withZone(ZoneId otraZona) {
            return Clock.fixed(instante, otraZona);
        }

        @Override
        public Instant instant() {
            return instante;
        }
    }
}