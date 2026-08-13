package difabelzone.backend.event;

public record OrderPlacedEvent(Long orderId, String email) {
}
