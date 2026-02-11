package simple.model;

import java.time.LocalDate;

public record User(long id, String username, String email, String pass, Role role, LocalDate dob) {
}
