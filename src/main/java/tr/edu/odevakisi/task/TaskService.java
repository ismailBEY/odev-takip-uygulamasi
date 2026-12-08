package tr.edu.odevakisi.task;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TaskService {
    private final TaskRepository repository;

    public TaskService(TaskRepository repository) { this.repository = repository; }

    public List<Task> findAll() { return repository.findAll(); }

    public Task create(String title) {
        if (title == null || title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Görev adı boş olamaz.");
        }
        return repository.save(new Task(title));
    }

    @Transactional
    public Task markCompleted(Long id) {
        Task task = findById(id);
        task.setCompleted(true);
        return task;
    }

    public void delete(Long id) { repository.delete(findById(id)); }

    private Task findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Görev bulunamadı."));
    }
}
