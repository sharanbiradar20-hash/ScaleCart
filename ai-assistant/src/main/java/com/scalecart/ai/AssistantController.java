package com.scalecart.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {
    private final AssistantService service;
    public AssistantController(AssistantService service) {
        this.service = service;
    }
    public record AskRequest(@NotBlank @Size(max = 1000) String question) {}
    @PostMapping("/ask") public AssistantService.Answer ask(@Valid @RequestBody AskRequest req) {
        return service.ask(req.question());
    }
}
