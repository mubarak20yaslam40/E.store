package simple.model;

import java.time.ZonedDateTime;

public record Booking(long id, long userId, long boatId, ZonedDateTime start, ZonedDateTime end, Status status, int priceCents) {}
