package IDUKA.rw.Smart.IDUKA.dto;

public record OwnerProfileUpdateRequest(
        String profilePicture,
        String mobileMoneyNumber,
        String momoPayCode,
        String airtelMoneyNumberOrCode) {
}
