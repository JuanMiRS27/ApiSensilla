package com.example.demo.task;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface TaskRepository extends ReactiveCrudRepository<Task, Long> {

    Flux<Task> findAllByStatusOrderByDueDateAsc(TaskStatus status);
}
