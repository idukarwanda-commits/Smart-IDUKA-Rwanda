package IDUKA.rw.Smart.IDUKA.dto;

public record OwnerRegistrationRequest(
        String email,
        String password,
        String shopName,
        String location,
        String preferredLanguage) {
}
