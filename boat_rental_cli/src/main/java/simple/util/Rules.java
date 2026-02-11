package simple.util;

import simple.model.DayType;

import java.time.*;

public class Rules {
    public static LocalTime roundToSlot(LocalTime t, int slotMinutes) {
        int mins = t.getHour() * 60 + t.getMinute();
        int rem = mins % slotMinutes;
        int result = rem == 0 ? mins : mins + (slotMinutes - rem);
        int h = result / 60;
        int m = result % 60;
        return LocalTime.of(h % 24, m);
    }

    public static boolean overlaps(ZonedDateTime s1, ZonedDateTime e1, ZonedDateTime s2, ZonedDateTime e2) {
        return s1.isBefore(e2) && s2.isBefore(e1);
    }

    public static DayType dayType(LocalDate d) {
        DayOfWeek w = d.getDayOfWeek();
        return (w == DayOfWeek.SATURDAY || w == DayOfWeek.SUNDAY) ? DayType.WEEKEND : DayType.WEEKDAY;
    }

    public static boolean notPast(LocalDate d) {
        return !d.isBefore(LocalDate.now());
    }
}
