package tr.edu.odevakisi.task;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class TaskPageController {
    private final TaskService service;

    public TaskPageController(TaskService service) { this.service = service; }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("tasks", service.findAll());
        return "index";
    }
}
