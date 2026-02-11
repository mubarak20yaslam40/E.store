package simple.service;

import simple.model.*;
import simple.repo.Repo;
import simple.util.Rules;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class BoatService {
    private final Repo repo;

    public BoatService(Repo repo) { this.repo = repo; }

    public List<Boat> listAvailable(String category, LocalDate date, LocalTime start, long minutes) {
        LocalTime rounded = Rules.roundToSlot(start, 30);
        ZonedDateTime s = ZonedDateTime.of(date, rounded, ZoneId.systemDefault());
        ZonedDateTime e = s.plusMinutes(minutes);

        return repo.allBoats().stream()
                .filter(b -> b.category().equalsIgnoreCase(category) && b.active())
                .filter(b -> {
                    // check maintenance
                    for (Maint m : repo.maints) if (m.boatId() == b.id() && Rules.overlaps(m.start(), m.end(), s, e)) return false;
                    // check bookings
                    List<Booking> bs = repo.bookingsForBoat(b.id());
                    for (Booking bk : bs) if (Rules.overlaps(bk.start(), bk.end(), s, e)) return false;
                    // check prep: any booking that ends before s but within prep minutes
                    for (Booking bk : bs) {
                        if (bk.end().isBefore(s)) {
                            ZonedDateTime prepEnd = bk.end().plusMinutes(b.prepMinutes());
                            if (!prepEnd.isBefore(s)) return false;
                        }
                    }
                    return true;
                })
                .collect(Collectors.toList());
    }

    public int getHourlyRate(LocalDate date, String category) {
        Integer specific = repo.getRateByDay(date.getDayOfWeek(), category);
        if (specific != null) return specific;
        DayType dt = Rules.dayType(date);
        Integer fallback = repo.getFallbackRate(dt, category);
        if (fallback != null) return fallback;
        throw new IllegalStateException("No rate for category " + category);
    }
}
