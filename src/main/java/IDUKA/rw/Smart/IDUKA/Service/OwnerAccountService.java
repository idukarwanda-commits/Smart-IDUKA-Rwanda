package IDUKA.rw.Smart.IDUKA.Service;

import IDUKA.rw.Smart.IDUKA.Model.OwnerAccount;
import IDUKA.rw.Smart.IDUKA.Model.Shop;
import IDUKA.rw.Smart.IDUKA.Repository.OwnerAccountRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ShopRepository;
import IDUKA.rw.Smart.IDUKA.dto.OwnerProfileUpdateRequest;
import IDUKA.rw.Smart.IDUKA.dto.OwnerRegistrationRequest;
import IDUKA.rw.Smart.IDUKA.dto.ShopResponse;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OwnerAccountService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PROFILE_PICTURE_PATTERN =
            Pattern.compile("^data:image/(png|jpeg|webp);base64,[A-Za-z0-9+/]+={0,2}$");
    private static final int MAX_PROFILE_PICTURE_LENGTH = 1_400_000;

    private final OwnerAccountRepository ownerRepository;
    private final ShopRepository shopRepository;
    private final PasswordEncoder passwordEncoder;

    public OwnerAccountService(
            OwnerAccountRepository ownerRepository,
            ShopRepository shopRepository,
            PasswordEncoder passwordEncoder) {
        this.ownerRepository = ownerRepository;
        this.shopRepository = shopRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ShopResponse register(OwnerRegistrationRequest request) {
        if (request == null || request.email() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner email is required");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (email.length() > 254 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid email address");
        }
        if (request.password() == null || request.password().length() < 12) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Password must contain at least 12 characters");
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Password must be no more than 72 UTF-8 bytes");
        }
        if (request.shopName() == null || request.shopName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shop name is required");
        }
        if (request.shopName().trim().length() > 160) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shop name must be 160 characters or fewer");
        }

        if (ownerRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An owner account already exists for that email");
        }

        OwnerAccount owner = new OwnerAccount();
        owner.setEmail(email);
        owner.setPasswordHash(passwordEncoder.encode(request.password()));
        Shop shop = new Shop();
        shop.setName(request.shopName().trim());
        shop.setLocation(trimToNull(request.location()));
        shop.setPreferredLanguage(normalizeLanguage(request.preferredLanguage()));
        try {
            owner = ownerRepository.save(owner);
            shop.setOwner(owner);
            shop = shopRepository.save(shop);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Unable to create the owner account; verify the email is not already registered");
        }
        return ShopResponse.from(shop);
    }

    @Transactional(readOnly = true)
    public ShopResponse getShopProfile(String email) {
        return shopRepository.findByOwnerEmailIgnoreCase(email)
                .map(ShopResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner shop not found"));
    }

    @Transactional
    public ShopResponse updateOwnerProfile(String email, OwnerProfileUpdateRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Profile details are required");
        }
        String profilePicture = trimToNull(request.profilePicture());
        if (profilePicture != null
                && (profilePicture.length() > MAX_PROFILE_PICTURE_LENGTH
                || !PROFILE_PICTURE_PATTERN.matcher(profilePicture).matches())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Profile picture must be a PNG, JPEG, or WebP image up to 1 MB");
        }

        Shop shop = shopRepository.findByOwnerEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner shop not found"));
        shop.setProfilePicture(profilePicture);
        shop.setMobileMoneyNumber(validateOptionalLength(request.mobileMoneyNumber(), 40, "Mobile money number"));
        shop.setMomoPayCode(validateOptionalLength(request.momoPayCode(), 80, "MoMo Pay code"));
        shop.setAirtelMoneyNumberOrCode(
                validateOptionalLength(request.airtelMoneyNumberOrCode(), 80, "Airtel Money number or code"));
        return ShopResponse.from(shopRepository.save(shop));
    }

    private String normalizeLanguage(String language) {
        String normalized = language == null || language.isBlank()
                ? "rw" : language.trim().toLowerCase(Locale.ROOT);
        if (!normalized.equals("rw") && !normalized.equals("en")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Language must be rw or en");
        }
        return normalized;
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String validateOptionalLength(String value, int maxLength, String fieldName) {
        String normalized = trimToNull(value);
        if (normalized != null && normalized.length() > maxLength) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, fieldName + " must be " + maxLength + " characters or fewer");
        }
        return normalized;
    }
}
