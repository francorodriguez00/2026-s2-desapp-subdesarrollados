# AGENTS.md — Reglas del proyecto Furbo

Este archivo son las reglas fijas del proyecto. Aplicalas en **cada** tarea, aunque el prompt no las mencione.

## 0. Prioridades y alcance

1. **El enunciado manda.** La fuente de verdad es `recursos/2026.2doSem.DocumentoDeVisión.md`. Si una tarea, este archivo o el código lo contradicen, gana el enunciado. Si no está claro, preguntá antes de implementar.
2. **Después, este archivo.** Después, el prompt de la tarea.
3. **No es retroactivo.** Estas reglas son para el código **nuevo** o el que la tarea te pide modificar. No refactorices, no renombres ni "arregles" código existente que no forma parte de la tarea, aunque no cumpla estas reglas.
4. **Si algo ya existe, se usa como está.** Si un endpoint, una clase o un nombre ya existe y difiere del enunciado (ej. `/users/portfolio` en vez de `/users/:id/portfolio`, `/valuation/recalculate` en vez de `/quotes/recalculate`), se mantiene el existente. No crees duplicados.
5. Hacé **solo** lo que pide la tarea. Si ves algo roto fuera del alcance, mencionalo en el reporte final, no lo toques.

## 1. Mapa del repo

| Carpeta | Qué es |
|---|---|
| `TP-Furbo/` | Backend. Spring Boot 3.3.5, Java 21, Gradle, PostgreSQL, Lombok, springdoc, JWT (jjwt). Paquete `com.furbo`. |
| `TP-Furbo-Frontend/` | Frontend. React 19 + Vite + TypeScript + axios + react-router + lucide-react. |
| `scraper/` | Scraper de WhoScored en Python. **Terminado**: tocalo solo si la tarea lo pide. |
| `recursos/` | Documento de visión (enunciado). |
| `.specify/`, `specs/`, `TP-Furbo/specs/`, `.opencode/commands/speckit.*` | **Obsoletos.** No se usa Spec Kit ni SDD. No los leas como reglas (en particular `.specify/memory/constitution.md` **no aplica**), no los actualices y no crees archivos de spec, plan o tasks. |

El entorno es **Windows con PowerShell**. Los comandos que propongas o ejecutes tienen que ser de PowerShell (ej. `.\gradlew test`, no `./gradlew`).

## 2. Reglas de dominio (no romper)

- Ligas: solo las 5 del enunciado (enum `League`).
- Cada jugador tiene **100 tokens** emitidos. El dueño inicial de todos es el **superusuario** (`admin@furbo.com`, creado por `SeedConfig`). Las compras iniciales son contra él.
- Los usuarios **no son jugadores**. Al registrarse arrancan con 100 créditos de saldo.
- Precio vigente de un jugador: siempre a través de `PriceProvider` (hoy `QuotedPriceProvider`, `@Primary`: última cotización del histórico, leída del snapshot del ranking en caché, con fallback a 1 crédito). No calcules precios por otro lado.
- Cada cotización queda en el histórico (`PlayerQuote`) con la **estrategia y versión** usadas. Las cotizaciones no se editan ni se borran.
- Dinero y precios: siempre `BigDecimal`, nunca `double`/`float`.
- Toda operación que mueve saldo o tokens va en un método de service `@Transactional` y registra la operación (`Transaction`/`Trade`). Si algo falla, no puede quedar a medias.
- El identificador de jugador en el mercado es `Player.id`. `externalId` es solo para la importación desde football-data.
- El ranking y el catálogo sin fecha muestran el precio vigente (la última cotización), sea de la estrategia que sea. Si se activa otra estrategia, los precios cambian recién con el próximo recálculo.

## 3. Arquitectura del backend

Capas del enunciado: **Controllers → Services → Repositories**, más **Adapters** para APIs externas.

| Paquete | Qué va ahí |
|---|---|
| `controller` | Endpoints REST y `GlobalExceptionHandler`. |
| `service` (y subpaquetes por tema: `valuation`, `matching`) | Lógica de negocio. |
| `repository` (`repository.specs` para Specifications) | Spring Data JPA. |
| `model` (`model.enums`) | Entidades JPA y enums. |
| `adapter.dto` / `adapter.dto.external` | DTOs de la API propia / de APIs externas. |
| `exceptions` | Excepciones propias. |
| `security` | JWT, filtro y hashing. |
| `config` | Configuración, seeds y runners de arranque. |

Reglas para código nuevo:

- **Un controller solo habla con services.** No inyectes repositorios en controllers. Para obtener el usuario logueado, recibí `Principal` y resolvelo con un método de service (ej. en `UserService`), no con `UserRepository`.
- **Inyección por constructor** (campos `private final`). No uses `@Autowired` en campos. Modelo: `ValuationAdminController`, `QuotedPriceProvider`.
- **DTOs como `record`** en `adapter.dto`, con sufijo `DTO`. No los declares adentro del controller.
- **No expongas entidades JPA** en las respuestas: mapeá a un DTO.
- **Nada de `Map<String, Object>` como body** de request o response: usá un DTO tipado.
- Para listados, usá `Pageable` (los límites ya están en `application.properties`: 50 por defecto, 100 como máximo).
- Lógica de negocio en services, no en controllers ni en entidades con dependencias.
- Base de datos con `ddl-auto=update`: los campos nuevos de entidades existentes van **nullable o con default**. Nunca borres ni renombres columnas o tablas. No ejecutes SQL destructivo. Para consultas frecuentes nuevas, agregá `@Index` en la entidad.
- Filtros opcionales en consultas: no uses (:param IS NULL OR campo = :param) en JPQL ni en SQL nativo. Con Postgres falla cuando el parámetro llega nulo. Resolvé los opcionales en el service (límites por defecto, consultas derivadas o Specification, como PlayerSpecs).

## 4. Nombres e idioma

- **Si el concepto ya existe en el código, usá su nombre exacto** aunque esté en inglés. Glosario: cotización = `PlayerQuote`/`Quote`, jugador = `Player`, posición de un usuario = `PosicionPorJugador`, oferta de venta = `SellOffer`, orden = `Order`, operación = `Transaction`/`Trade`, estrategia = `ValuationStrategy`/`StrategyConfig`, estadísticas = `PlayerSeasonStats`.
- **Si es un concepto de dominio nuevo**, nombralo en español. **Lo técnico va en inglés**: sufijos y patrones (`Service`, `Repository`, `Controller`, `DTO`, `Config`, `Provider`), verbos genéricos (`get`, `find`, `save`).
- **Todo mensaje que ve el usuario va en español**: mensajes de error de la API, textos del frontend, validaciones.
- Logs: preferentemente en español, sin datos sensibles.

## 5. Manejo de errores

- No uses `ResponseStatusException`, `RuntimeException` genérica ni `IllegalStateException`/`IllegalArgumentException` para errores nuevos de negocio. Usá **excepciones propias** en `exceptions/` (extienden `RuntimeException`) y mapealas en `GlobalExceptionHandler`.
- Las que necesites y no existan, creálas en el momento con estos nombres:

| Excepción | HTTP | Cuándo |
|---|---|---|
| `NotFoundException` | 404 | El recurso pedido no existe. |
| `BusinessRuleException` | 422 | Se viola una regla de negocio (saldo insuficiente, stock insuficiente, etc.). |
| `ConflictException` | 409 | Duplicado o estado incompatible. |
| `MethodArgumentNotValidException` (de Spring) | 400 | Falla de `@Valid`. |

- Los handlers nuevos devuelven **siempre** el mismo JSON, como record `ErrorResponseDTO` en `adapter.dto` (crealo si no existe):
  ```json
  { "status": 422, "message": "Saldo insuficiente", "timestamp": "2026-11-28T16:00:00", "details": [] }
  ```
  `details` lleva los errores por campo cuando es una validación; si no, va vacío.
- Los handlers existentes no se modifican (no es retroactivo).
- En el frontend, mostrá el error así: `err.response?.data?.message ?? err.response?.data ?? 'Mensaje genérico en español'`. Así funciona con el formato nuevo y con el viejo.
- Existe un handler genérico para Exception: loguea y responde 500 con ErrorResponseDTO, respetando el status de las excepciones de Spring que implementan ErrorResponse. /error está permitido en SecurityConfig. Si ves un 403 en un endpoint público, casi seguro es una excepción tapada: buscá el error real en el log.

## 6. Validación y documentación de la API

- Todo request body nuevo lleva `@Valid` y el DTO tiene sus restricciones (`@NotNull`, `@Positive`, `@Email`, `@Size`, etc.). Los path params y query params también se validan.
- Todo endpoint nuevo lleva `@Operation(summary = "...")` en español. Si el controller es nuevo, agregá `@Tag`. Si el endpoint devuelve errores, documentalos con `@ApiResponse`.
- Si agregás un endpoint público (sin login), sumalo a `SecurityConfig` de forma explícita.

## 7. Configuración, perfiles y arranque

| Archivo | Para qué |
|---|---|
| `src/main/resources/application.properties` | Configuración principal. |
| `src/main/resources/application-<perfil>.properties` | Overrides de un perfil (ej. `application-whoscored-relink.properties`). |
| `src/test/resources/application.properties` | Lo usan los `@DataJpaTest` / `@WebMvcTest`. **En tests reemplaza al de main.** |
| `src/test/resources/application-test.properties` | Lo usan los tests de integración. |

- Las propiedades nuevas del proyecto van con prefijo `furbo.` y valor por defecto (`@Value("${furbo.x.y:default}")` o `@ConfigurationProperties`).
- Si una propiedad nueva es obligatoria para que levante el contexto, agregala también en `application-test.properties`.
- Los **runners de arranque nuevos** (`ApplicationRunner`) llevan `@Order` (los existentes usan 1 a 4) y una **propiedad para apagarlos** (`@ConditionalOnProperty`, ej. `furbo.football-data.fetch-on-startup`). Nada pesado puede correr al arrancar sin poder desactivarlo.
- No muevas, fusiones ni borres archivos de properties existentes.

## 8. Integraciones externas, logs y requisitos no funcionales

- Las llamadas a APIs externas van en services o adapters dedicados, con timeout y manejo de error. **Si el proveedor falla, el sistema sigue funcionando con los datos locales** (enunciado, punto 7): logueá el error y no tires abajo el request ni el arranque.
- Logs: usá `@Slf4j`. Nunca `System.out` ni `printStackTrace`. Logueá el inicio y el fin de procesos batch con cantidades (procesados, fallidos). Nunca loguees contraseñas ni tokens.
- Si una tarea toca algo que el enunciado pide como no funcional (scheduler, caché, health checks/métricas, correlation IDs, auditoría inmutable de transacciones, índices), implementalo como lo pide el enunciado, punto 5.
- Caché
  - Hay caché en memoria con Caffeine sobre Spring Cache (CacheConfig, propiedades spring.cache.*). Hoy existe un solo caché, rankingSnapshot: el ranking vigente completo, que usan GET /players (sin date), GET /players/ranking y QuotedPriceProvider.
  - Se invalida por evento, después del commit: cualquier cambio que modifique precios (cotizaciones nuevas) o la lista de jugadores (jugadores nuevos) tiene que publicar RankingDesactualizadoEvent. RankingCacheListener invalida y recalienta el caché en AFTER_COMMIT. Si agregás una forma nueva de crear cotizaciones o jugadores, publicá el evento. Nunca invalides el caché adentro de la transacción.
  - Los métodos @Cacheable van en un bean distinto del que los llama (la auto-invocación no pasa por el proxy).
  - Para cachear algo nuevo: agregá su nombre a spring.cache.cache-names, definí qué evento lo invalida y sumalo a las métricas de caché de /admin/metrics. No cachees datos que cambian en cada operación (saldos, posiciones, órdenes).

## 9. Tests

- **Cobertura mínima en SonarCloud: 80%.** Testeá lo que tiene lógica, sin inflar:
  - **Lógica nueva en un service** → test unitario con Mockito (`@ExtendWith(MockitoExtension.class)`, `@Mock`, `@InjectMocks`). Modelo: `QuotationServiceTest`.
  - **Endpoint nuevo** → `@WebMvcTest` (modelo: `PlayerControllerTest`), excluyendo `JwtAuthenticationFilter`, con `@AutoConfigureMockMvc(addFilters = false)`. Usá `@MockBean` (es Spring Boot 3.3.5, no existe `@MockitoBean`).
  - **Flujo transaccional nuevo** (mueve saldo o tokens, o cruza varios services y la BD) → test de integración que extienda `BaseIntegrationTest` (Testcontainers con Postgres).
  - **No testees** DTOs, entidades, config ni excepciones (están excluidos del coverage) ni getters/setters.
- Ubicación: `com.furbo.unit.service`, `com.furbo.unit.controller`, `com.furbo.integration`, `com.furbo.repository`. Nombre de clase: `<Clase>Test`. Nombre de método: `metodo_escenario_resultadoEsperado`.
- **No corras la suite entera por cada cambio chico.** Corré los tests afectados: `.\gradlew test --tests "com.furbo.unit.service.MiServiceTest"`. La suite completa (`.\gradlew test`), una vez al final de la tarea.
- Nunca deshabilites, borres ni debilites un test existente para que pase. Si un test existente se rompe por tu cambio, decilo en el reporte.
- Toda consulta nueva con @Query (JPQL o nativa) lleva un test contra Postgres real (Testcontainers) en com.furbo.repository. Un mock del repositorio no prueba que la consulta funcione.

## 10. Frontend

- Estilo **minimalista y responsivo**. Los datos financieros (precios, ganancia/pérdida, saldo) tienen que verse claros.
- Llamadas a la API: solo desde `src/api/<tema>Service.ts`, usando la instancia de `axiosConfig.ts` (ya agrega el token y maneja el 401). No uses `fetch` ni axios suelto en las páginas.
- Tipá todo: interfaces en `src/types/` o en el service. **No uses `any`** en código nuevo.
- Páginas en `src/pages/`, componentes reutilizables en `src/components/`, layout en `src/layouts/`.
- No agregues librerías nuevas (UI, estado, gráficos) sin decirlo explícitamente en el reporte y justificarlo.
- Antes de terminar, corré `npm run build` y `npm run lint`.

## 11. Prohibido

- **Nada de git**: ni commit, ni add, ni branch, ni push, ni stash.
- Crear archivos de spec, plan o tasks, o usar Spec Kit.
- Dejar archivos sueltos en el repo: salidas de comandos (`build_errors.txt`, `test_output.txt`, etc.), notas, scripts temporales. Si necesitás uno, borralo antes de terminar.
- Hardcodear datos de prueba en código productivo.
- Tocar `furbo_antes_relink.dump`, `scraper/cache` o `scraper/chrome-profile`.
- Agregar dependencias a `build.gradle` o `package.json` sin decirlo en el reporte.

## 12. Cómo terminar una tarea

- **No digas que algo funciona si no lo verificaste.** Prohibido dejar stubs, métodos vacíos, `TODO` silenciosos o datos simulados y reportar la tarea como terminada. Si algo quedó incompleto, decilo con todas las letras.
- El reporte final tiene que incluir:
  1. **Archivos creados y modificados** (ruta completa).
  2. **Qué verificaste y cómo**: comando exacto y resultado (ej. "`.\gradlew test --tests ...` → 6 tests OK").
  3. **Pendientes o dudas**: lo que no hiciste, lo que asumiste y por qué.
  4. **Fuera de alcance**: problemas que viste y no tocaste.
