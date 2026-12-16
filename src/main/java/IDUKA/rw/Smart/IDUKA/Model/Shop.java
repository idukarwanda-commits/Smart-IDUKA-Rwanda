package IDUKA.rw.Smart.IDUKA.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "shops")
public class Shop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_account_id", nullable = false, unique = true)
    private OwnerAccount owner;

    @Column(nullable = false)
    private String name;

    private String location;

    @Column(nullable = false, length = 3)
    private String currency = "RWF";

    @Column(nullable = false, length = 10)
    private String preferredLanguage = "rw";

    @Column(nullable = false, length = 50)
    private String timeZone = "Africa/Kigali";

    @Column(columnDefinition = "TEXT")
    private String profilePicture;

    @Column(length = 40)
    private String mobileMoneyNumber;

    @Column(length = 80)
    private String momoPayCode;

    @Column(length = 80)
    private String airtelMoneyNumberOrCode;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public OwnerAccount getOwner() { return owner; }
    public void setOwner(OwnerAccount owner) { this.owner = owner; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getPreferredLanguage() { return preferredLanguage; }
    public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
    public String getTimeZone() { return timeZone; }
    public void setTimeZone(String timeZone) { this.timeZone = timeZone; }
    public String getProfilePicture() { return profilePicture; }
    public void setProfilePicture(String profilePicture) { this.profilePicture = profilePicture; }
    public String getMobileMoneyNumber() { return mobileMoneyNumber; }
    public void setMobileMoneyNumber(String mobileMoneyNumber) { this.mobileMoneyNumber = mobileMoneyNumber; }
    public String getMomoPayCode() { return momoPayCode; }
    public void setMomoPayCode(String momoPayCode) { this.momoPayCode = momoPayCode; }
    public String getAirtelMoneyNumberOrCode() { return airtelMoneyNumberOrCode; }
    public void setAirtelMoneyNumberOrCode(String airtelMoneyNumberOrCode) {
        this.airtelMoneyNumberOrCode = airtelMoneyNumberOrCode;
    }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
