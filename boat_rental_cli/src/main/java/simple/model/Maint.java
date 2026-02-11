package simple.model;

import java.time.ZonedDateTime;

public record Maint(long id, long boatId, ZonedDateTime start, ZonedDateTime end, boolean autoFlag, boolean wasActive, String note) {}
