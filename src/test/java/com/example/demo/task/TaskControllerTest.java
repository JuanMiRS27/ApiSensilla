package com.example.demo.task;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

class TaskControllerTest {

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        TaskController controller = new TaskController(new StubTaskService());
        webTestClient = WebTestClient.bindToController(controller)
                .controllerAdvice(new com.example.demo.shared.GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnTasks() {
        webTestClient.get()
                .uri("/api/tasks")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].title").isEqualTo("Preparar despliegue")
                .jsonPath("$[0].status").isEqualTo("PENDING");
    }

    @Test
    void shouldCreateTask() {
        webTestClient.post()
                .uri("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "title": "Subir API",
                          "description": "Configurar docker",
                          "status": "IN_PROGRESS",
                          "dueDate": "%s"
                        }
                        """.formatted(LocalDate.now().plusDays(1)))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(3)
                .jsonPath("$.status").isEqualTo("IN_PROGRESS");
    }

    @Test
    void shouldValidateRequest() {
        webTestClient.post()
                .uri("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "title": "",
                          "status": "DONE"
                        }
                        """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.message").isEqualTo("Request validation failed");
    }

    private static final class StubTaskService extends TaskService {

        private final Map<Long, TaskResponse> storage = new LinkedHashMap<>();

        private StubTaskService() {
            super(new NoOpTaskRepository());
            storage.put(1L, new TaskResponse(
                    1L,
                    "Preparar despliegue",
                    "Cloud Run y Postgres",
                    TaskStatus.PENDING,
                    LocalDate.now().plusDays(2),
                    LocalDateTime.now(),
                    LocalDateTime.now()
            ));
            storage.put(2L, new TaskResponse(
                    2L,
                    "Probar Postman",
                    "Validar rutas del despliegue",
                    TaskStatus.IN_PROGRESS,
                    LocalDate.now().plusDays(3),
                    LocalDateTime.now(),
                    LocalDateTime.now()
            ));
        }

        @Override
        public Flux<TaskResponse> findAll(TaskStatus status) {
            return Flux.fromStream(storage.values().stream()
                    .filter(task -> status == null || task.status() == status)
                    .sorted(Comparator.comparing(TaskResponse::id)));
        }

        @Override
        public Mono<TaskResponse> create(TaskRequest request) {
            long id = storage.size() + 1L;
            TaskResponse response = new TaskResponse(
                    id,
                    request.title(),
                    request.description(),
                    request.status(),
                    request.dueDate(),
                    LocalDateTime.now(),
                    LocalDateTime.now()
            );
            storage.put(id, response);
            return Mono.just(response);
        }
    }

    private static final class NoOpTaskRepository implements TaskRepository {

        @Override
        public <S extends Task> Mono<S> save(S entity) {
            return Mono.error(new UnsupportedOperationException());
        }

        @Override
        public <S extends Task> Flux<S> saveAll(Iterable<S> entities) {
            return Flux.error(new UnsupportedOperationException());
        }

        @Override
        public <S extends Task> Flux<S> saveAll(org.reactivestreams.Publisher<S> entityStream) {
            return Flux.error(new UnsupportedOperationException());
        }

        @Override
        public Mono<Task> findById(Long aLong) {
            return Mono.empty();
        }

        @Override
        public Mono<Task> findById(org.reactivestreams.Publisher<Long> id) {
            return Mono.empty();
        }

        @Override
        public Mono<Boolean> existsById(Long aLong) {
            return Mono.just(false);
        }

        @Override
        public Mono<Boolean> existsById(org.reactivestreams.Publisher<Long> id) {
            return Mono.just(false);
        }

        @Override
        public Flux<Task> findAll() {
            return Flux.empty();
        }

        @Override
        public Flux<Task> findAllById(Iterable<Long> longs) {
            return Flux.empty();
        }

        @Override
        public Flux<Task> findAllById(org.reactivestreams.Publisher<Long> idStream) {
            return Flux.empty();
        }

        @Override
        public Mono<Long> count() {
            return Mono.just(0L);
        }

        @Override
        public Mono<Void> deleteById(Long aLong) {
            return Mono.empty();
        }

        @Override
        public Mono<Void> deleteById(org.reactivestreams.Publisher<Long> id) {
            return Mono.empty();
        }

        @Override
        public Mono<Void> delete(Task entity) {
            return Mono.empty();
        }

        @Override
        public Mono<Void> deleteAllById(Iterable<? extends Long> longs) {
            return Mono.empty();
        }

        @Override
        public Mono<Void> deleteAll(Iterable<? extends Task> entities) {
            return Mono.empty();
        }

        @Override
        public Mono<Void> deleteAll(org.reactivestreams.Publisher<? extends Task> entityStream) {
            return Mono.empty();
        }

        @Override
        public Mono<Void> deleteAll() {
            return Mono.empty();
        }

        @Override
        public Flux<Task> findAllByStatusOrderByDueDateAsc(TaskStatus status) {
            return Flux.empty();
        }
    }
}
