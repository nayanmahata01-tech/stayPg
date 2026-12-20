package workshop.staypg;

import java.time.LocalDateTime;

public record RentRow(Booking stay, Integer paidAmount, LocalDateTime receivedAt) {
    public int amount() { return paidAmount == null ? stay.rent : paidAmount; }
}
