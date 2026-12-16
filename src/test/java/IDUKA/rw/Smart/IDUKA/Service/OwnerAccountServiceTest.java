package IDUKA.rw.Smart.IDUKA.Service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import IDUKA.rw.Smart.IDUKA.Model.OwnerAccount;
import IDUKA.rw.Smart.IDUKA.Model.Shop;
import IDUKA.rw.Smart.IDUKA.Repository.OwnerAccountRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ShopRepository;
import IDUKA.rw.Smart.IDUKA.dto.OwnerProfileUpdateRequest;
import IDUKA.rw.Smart.IDUKA.dto.OwnerRegistrationRequest;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class OwnerAccountServiceTest {

    private final OwnerAccountRepository ownerRepository =
            org.mockito.Mockito.mock(OwnerAccountRepository.class);
    private final ShopRepository shopRepository = org.mockito.Mockito.mock(ShopRepository.class);
    private final OwnerAccountService service = new OwnerAccountService(
            ownerRepository, shopRepository, new BCryptPasswordEncoder());

    @Test
    void registersOwnerWithHashedPasswordAndRwandaDefaults() {
        when(ownerRepository.existsByEmailIgnoreCase("owner@example.rw")).thenReturn(false);
        when(ownerRepository.save(org.mockito.ArgumentMatchers.any(OwnerAccount.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(shopRepository.save(org.mockito.ArgumentMatchers.any(Shop.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.register(new OwnerRegistrationRequest(
                " Owner@Example.RW ", "a-secure-password-123", "My Shop", "Kigali", null));

        assertEquals("owner@example.rw", response.ownerEmail());
        assertEquals("RWF", response.currency());
        assertEquals("rw", response.preferredLanguage());
        assertEquals("Africa/Kigali", response.timeZone());
        var ownerCaptor = org.mockito.ArgumentCaptor.forClass(OwnerAccount.class);
        verify(ownerRepository).save(ownerCaptor.capture());
        assertNotEquals("a-secure-password-123", ownerCaptor.getValue().getPasswordHash());
        verify(shopRepository).save(org.mockito.ArgumentMatchers.argThat(
                shop -> shop.getOwner() == ownerCaptor.getValue()));
    }

    @Test
    void rejectsShortPasswordsBeforePersistingAccount() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.register(new OwnerRegistrationRequest(
                        "owner@example.rw", "short", "My Shop", null, null)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(ownerRepository, never()).save(org.mockito.ArgumentMatchers.any(OwnerAccount.class));
    }

    @Test
    void profileLookupOnlyReturnsTheRequestedOwnersShop() {
        OwnerAccount owner = new OwnerAccount();
        owner.setEmail("owner@example.rw");
        Shop shop = new Shop();
        shop.setOwner(owner);
        shop.setName("My Shop");
        when(shopRepository.findByOwnerEmailIgnoreCase("owner@example.rw")).thenReturn(Optional.of(shop));

        var response = service.getShopProfile("owner@example.rw");

        assertEquals("My Shop", response.name());
        assertEquals("owner@example.rw", response.ownerEmail());
    }

    @Test
    void updatesOnlyTheRequestedOwnersProfileAndPaymentDetails() {
        OwnerAccount owner = new OwnerAccount();
        owner.setEmail("owner@example.rw");
        Shop shop = new Shop();
        shop.setOwner(owner);
        shop.setName("My Shop");
        when(shopRepository.findByOwnerEmailIgnoreCase("owner@example.rw")).thenReturn(Optional.of(shop));
        when(shopRepository.save(shop)).thenReturn(shop);

        var response = service.updateOwnerProfile("owner@example.rw", new OwnerProfileUpdateRequest(
                "data:image/png;base64,aGVsbG8=", " +250 788 123 456 ", " 12345 ", " *182# "));

        assertEquals("data:image/png;base64,aGVsbG8=", response.profilePicture());
        assertEquals("+250 788 123 456", response.mobileMoneyNumber());
        assertEquals("12345", response.momoPayCode());
        assertEquals("*182#", response.airtelMoneyNumberOrCode());
        verify(shopRepository).save(shop);
    }

    @Test
    void rejectsUnsupportedProfilePicturesWithoutSaving() {
        OwnerAccount owner = new OwnerAccount();
        owner.setEmail("owner@example.rw");
        Shop shop = new Shop();
        shop.setOwner(owner);
        when(shopRepository.findByOwnerEmailIgnoreCase("owner@example.rw")).thenReturn(Optional.of(shop));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateOwnerProfile("owner@example.rw", new OwnerProfileUpdateRequest(
                        "data:text/html;base64,PGh0bWw+", null, null, null)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(shopRepository, never()).save(org.mockito.ArgumentMatchers.any(Shop.class));
    }
}
