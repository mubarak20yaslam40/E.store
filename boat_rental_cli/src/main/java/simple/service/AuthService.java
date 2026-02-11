package simple.service;

import simple.model.User;
import simple.repo.Repo;

import java.time.LocalDate;
import java.util.Optional;

public class AuthService {
    private final Repo repo;

    public AuthService(Repo repo) { this.repo = repo; }

    public Optional<User> signIn(String key, String pass) {
        Optional<User> u = repo.findUserByUsernameOrEmail(key);
        if (u.isPresent() && u.get().pass().equals(pass)) return u;
        return Optional.empty();
    }

    public User signUp(String username, String email, String pass, LocalDate dob) throws Exception {
        if (username == null || username.isBlank()) throw new Exception("username required");
        if (repo.usernameExists(username)) throw new Exception("username exists");
        if (pass == null || pass.length() < 8) throw new Exception("password min 8");
        int age = LocalDate.now().getYear() - dob.getYear();
        if (age < 18) throw new Exception("must be 18+");
        return repo.saveUser(username, email, pass, simple.model.Role.CUSTOMER, dob);
    }
}
