package IDUKA.rw.Smart.IDUKA.Controller;

import IDUKA.rw.Smart.IDUKA.Service.AssistantChatService;
import IDUKA.rw.Smart.IDUKA.dto.AssistantChatRequest;
import IDUKA.rw.Smart.IDUKA.dto.AssistantChatResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/assistant")
public class AssistantController {

    private final AssistantChatService assistantChatService;

    public AssistantController(AssistantChatService assistantChatService) {
        this.assistantChatService = assistantChatService;
    }

    @PostMapping("/chat")
    public AssistantChatResponse chat(@RequestBody AssistantChatRequest request) {
        return assistantChatService.chat(request);
    }
}
