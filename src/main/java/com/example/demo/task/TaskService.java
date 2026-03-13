package com.example.demo.task;

import com.example.demo.shared.ResourceNotFoundException;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public Flux<TaskResponse> findAll(TaskStatus status) {
        Flux<Task> tasks = status == null
                ? taskRepository.findAll()
                : taskRepository.findAllByStatusOrderByDueDateAsc(status);
        return tasks.map(TaskResponse::from);
    }

    public Mono<TaskResponse> findById(Long id) {
        return taskRepository.findById(id)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Task %d not found".formatted(id))))
                .map(TaskResponse::from);
    }

    public Mono<TaskResponse> create(TaskRequest request) {
        LocalDateTime now = LocalDateTime.now();
        Task task = new Task(
                null,
                request.title().trim(),
                sanitizeDescription(request.description()),
                request.status(),
                request.dueDate(),
                now,
                now
        );
        return taskRepository.save(task).map(TaskResponse::from);
    }

    public Mono<TaskResponse> update(Long id, TaskRequest request) {
        return taskRepository.findById(id)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Task %d not found".formatted(id))))
                .flatMap(existing -> {
                    Task updated = new Task(
                            existing.id(),
                            request.title().trim(),
                            sanitizeDescription(request.description()),
                            request.status(),
                            request.dueDate(),
                            existing.createdAt(),
                            LocalDateTime.now()
                    );
                    return taskRepository.save(updated);
                })
                .map(TaskResponse::from);
    }

    public Mono<Void> delete(Long id) {
        return taskRepository.findById(id)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Task %d not found".formatted(id))))
                .flatMap(taskRepository::delete);
    }

    private String sanitizeDescription(String description) {
        return description == null || description.isBlank() ? null : description.trim();
    }
}
