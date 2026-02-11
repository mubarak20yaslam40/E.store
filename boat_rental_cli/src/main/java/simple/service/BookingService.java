package simple.service;

import simple.model.Booking;
import simple.repo.Repo;

import java.io.IOException;
import java.time.ZonedDateTime;
import java.util.List;

public class BookingService {
    private final Repo repo;

    public BookingService(Repo repo) { this.repo = repo; }

    public Booking make(long userId, long boatId, ZonedDateTime s, ZonedDateTime e, int priceCents) throws IOException {
        // basic validation could be added here
        return repo.saveBooking(userId, boatId, s, e, priceCents);
    }

    public List<Booking> listAll() { return repo.bookings; }

    public List<Booking> bookingsForBoat(long boatId) { return repo.bookingsForBoat(boatId); }
}
