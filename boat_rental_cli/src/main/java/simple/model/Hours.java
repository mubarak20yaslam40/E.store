package simple.model;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record Hours(DayOfWeek day, LocalTime open, LocalTime close) {}
