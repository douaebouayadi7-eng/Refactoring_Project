package Hotel.domain.guest;

import java.math.BigDecimal;
import java.util.Objects;

public record StayEditDetails(StaySnapshot stay, BigDecimal roomPrice) {
    public StayEditDetails {
        Objects.requireNonNull(stay);
        if (roomPrice == null || roomPrice.signum()<0) {
            throw new IllegalArgumentException("Room price must be a non-negative amount.");
        }
    }

    public BigDecimal pendingAmount(BigDecimal deposit) {
        if (deposit == null||deposit.signum() < 0) {
            throw new IllegalArgumentException("Deposit must be a non-negative amount.");
        }
        // extra payment can make this negative
        return roomPrice.subtract(deposit);
    }
}
