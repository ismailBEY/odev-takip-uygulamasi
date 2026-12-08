package tr.edu.odevakisi.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {
    @Mock private TaskRepository repository;
    @InjectMocks private TaskService service;

    @Test
    void createTrimsTaskTitle() {
        when(repository.save(org.mockito.ArgumentMatchers.any(Task.class)))
                .thenAnswer(call -> call.getArgument(0));

        Task task = service.create("  Matematik ödevi  ");

        assertEquals("Matematik ödevi", task.getTitle());
        assertFalse(task.isCompleted());
    }

    @Test
    void markCompletedUpdatesTask() {
        Task task = new Task("Kitap oku");
        when(repository.findById(7L)).thenReturn(Optional.of(task));

        Task result = service.markCompleted(7L);

        assertTrue(result.isCompleted());
        verify(repository).findById(7L);
    }
}
