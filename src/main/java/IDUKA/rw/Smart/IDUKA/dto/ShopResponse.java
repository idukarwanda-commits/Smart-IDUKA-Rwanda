package IDUKA.rw.Smart.IDUKA.dto;

import IDUKA.rw.Smart.IDUKA.Model.Shop;
import java.time.LocalDateTime;

public record ShopResponse(
        Long id,
        String ownerEmail,
        String name,
        String location,
        String currency,
        String preferredLanguage,
        String timeZone,
        String profilePicture,
        String mobileMoneyNumber,
        String momoPayCode,
        String airtelMoneyNumberOrCode,
        LocalDateTime createdAt) {

    public static ShopResponse from(Shop shop) {
        return new ShopResponse(
                shop.getId(),
                shop.getOwner().getEmail(),
                shop.getName(),
                shop.getLocation(),
                shop.getCurrency(),
                shop.getPreferredLanguage(),
                shop.getTimeZone(),
                shop.getProfilePicture(),
                shop.getMobileMoneyNumber(),
                shop.getMomoPayCode(),
                shop.getAirtelMoneyNumberOrCode(),
                shop.getCreatedAt());
    }
}
