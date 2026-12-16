package IDUKA.rw.Smart.IDUKA.dto;

import java.util.List;

public record AssistantChatRequest(String message, List<AssistantChatMessage> history) {
}
