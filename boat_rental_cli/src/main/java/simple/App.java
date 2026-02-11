package simple;

import simple.model.*;
import simple.util.Rules;
import simple.repo.Repo;
import simple.service.*;
import simple.util.Console;

import java.io.File;
import java.time.*;
import java.util.List;

public class App {
    public static void main(String[] args) throws Exception {
        File dir = new File(System.getProperty("user.home"), "simple_boat_cli");
    Repo repo = new Repo(dir);
        AuthService auth = new AuthService(repo);
        BoatService boats = new BoatService(repo);
        BookingService bookings = new BookingService(repo);

    // language
    String lang = Console.ask("Language (en/nl) [en]: ");
    simple.texts.Texts.Lang chosen = "nl".equalsIgnoreCase(lang) ? simple.texts.Texts.Lang.NL : simple.texts.Texts.Lang.EN;
    simple.texts.Texts texts = new simple.texts.Texts(dir, chosen);

        simple.model.User currentUser = null;

        while (true) {
            // simple maintenance reconcile: if any maint is active, mark boats inactive
            reconcileMaintAuto(repo);

            Console.title(texts.t("menu.title"));
            String status = currentUser == null ? "[guest]" : "[" + currentUser.username() + "]";
            Console.info("status: " + status);
            String menu = "1) " + texts.t("menu.signin") + "\n2) " + texts.t("menu.signup") + "\n3) " + texts.t("menu.browse") + "\n4) " + texts.t("menu.listbook") + "\n5) " + texts.t("menu.exit");
            if (currentUser != null && currentUser.role() == simple.model.Role.ADMIN) menu += "\n6) Admin menu";
            Console.info(menu);
            String opt = Console.ask("choose: ");
            switch (opt) {
                case "1": {
                    if (currentUser == null) {
                        String key = Console.ask("username/email: ");
                        String pass = Console.ask("password: ");
                        var u = auth.signIn(key, pass);
                        if (u.isPresent()) {
                            currentUser = u.get();
                            Console.info("Signed in: " + currentUser.username());
                        } else Console.err("Invalid credentials");
                    } else {
                        // sign out
                        Console.info("Signed out: " + currentUser.username());
                        currentUser = null;
                    }
                } break;
                case "2": {
                    String un = Console.ask("username: ");
                    String em = Console.ask("email: ");
                    String pw = Console.ask("password: ");
                    String dobS = Console.ask("dob (YYYY-MM-DD): ");
                    try {
                        LocalDate dob = LocalDate.parse(dobS);
                        User newU = auth.signUp(un, em, pw, dob);
                        Console.info("Created user: " + newU.username());
                    } catch (Exception ex) { Console.err(ex.getMessage()); }
                } break;
                case "3": {
                    Console.info("Categories:");
                    repo.categories.values().forEach(c -> Console.info(c.code() + " - " + c.nameEn()));
                    String cat = Console.ask("category code: ");
                    String dateS = Console.ask("date (YYYY-MM-DD): ");
                    String timeS = Console.ask("start time (HH:mm): ");
                    String durS = Console.ask("duration minutes: ");
                    LocalDate date = LocalDate.parse(dateS);
                    LocalTime time = LocalTime.parse(timeS);
                    long minutes = Long.parseLong(durS);
                    List<Boat> avail = boats.listAvailable(cat, date, time, minutes);
                    if (avail.isEmpty()) { Console.info("No boats"); break; }
                    Console.info("Available:");
                    avail.forEach(b -> Console.info(b.id() + ": " + b.name() + " (prep " + b.prepMinutes() + "m)"));
                    String chosenBoat = Console.ask("choose boat id: ");
                    long bid = Long.parseLong(chosenBoat);
                    String uname = Console.ask("your username (must exist): ");
                    var uopt = repo.findUserByUsernameOrEmail(uname);
                    if (uopt.isEmpty()) { Console.err("user not found"); break; }
                    var u2 = uopt.get();
                    ZoneId zid = ZoneId.systemDefault();
                    LocalTime rounded = Rules.roundToSlot(time, 30);
                    ZonedDateTime s = ZonedDateTime.of(date, rounded, zid);
                    ZonedDateTime e = s.plusMinutes(minutes);
                    int hourly = boats.getHourlyRate(date, cat);
                    int priceCents = (int) Math.round(hourly * (minutes / 60.0));
                    Console.info("Price: " + (priceCents / 100.0) + " EUR");
                    String ok = Console.ask("confirm booking? (y/n): ");
                    if (!ok.equalsIgnoreCase("y")) { Console.info("aborted"); break; }
                    var bk = bookings.make(u2.id(), bid, s, e, priceCents);
                    Console.info("Booked: " + bk.id() + " price cents:" + bk.priceCents());
                } break;
                case "4": {
                    Console.info("Bookings:");
                    bookings.listAll().forEach(b -> Console.info(String.valueOf(b.id()) + " boat:" + b.boatId() + " user:" + b.userId() + " " + b.start() + "->" + b.end()));
                } break;
                case "6": {
                    if (currentUser == null || currentUser.role() != simple.model.Role.ADMIN) { Console.err("not allowed"); break; }
                    // admin menu loop
                    while (true) {
                        Console.info("Admin menu:\n1) List bookings\n2) Add category\n3) Delete category\n4) Add boat\n5) Add maintenance\n6) List maintenance\n0) Back");
                        String a = Console.ask("admin> ");
                        if ("0".equals(a)) break;
                        switch (a) {
                            case "1": repo.bookings.forEach(b -> Console.info(b.toString())); break;
                            case "2": {
                                String code = Console.ask("code: ");
                                String en = Console.ask("name en: ");
                                String nl = Console.ask("name nl: ");
                                int min = Integer.parseInt(Console.ask("cap min: ")); 
                                int max = Integer.parseInt(Console.ask("cap max: "));
                                try { repo.saveCategory(new simple.model.Category(code, en, nl, min, max)); Console.info("saved"); } catch (Exception ex) { Console.err(ex.getMessage()); }
                            } break;
                            case "3": {
                                String code = Console.ask("code: ");
                                try {
                                    boolean ok = repo.deleteCategoryGuarded(code);
                                    Console.info(ok ? "deleted" : "in use, cannot delete");
                                } catch (Exception ex) { Console.err(ex.getMessage()); }
                            } break;
                            case "4": {
                                String cat = Console.ask("category: ");
                                String name = Console.ask("name: ");
                                String serial = Console.ask("serial: ");
                                boolean active = Console.ask("active (true/false): ").equalsIgnoreCase("true");
                                int prep = Integer.parseInt(Console.ask("prep minutes: "));
                                try { repo.addBoat(cat, name, serial, active, prep); Console.info("boat added"); } catch (Exception ex) { Console.err(ex.getMessage()); }
                            } break;
                            case "5": {
                                long boatId = Long.parseLong(Console.ask("boat id: "));
                                String s = Console.ask("start (ISO ZonedDateTime): ");
                                String e = Console.ask("end   (ISO ZonedDateTime): ");
                                boolean auto = Console.ask("autoFlag (true/false): ").equalsIgnoreCase("true");
                                try { repo.saveMaint(boatId, ZonedDateTime.parse(s), ZonedDateTime.parse(e), auto, repo.boats.get(boatId).active(), Console.ask("note: ")); Console.info("maint saved"); } catch (Exception ex) { Console.err(ex.getMessage()); }
                            } break;
                            case "6": repo.maints.forEach(m -> Console.info(m.toString())); break;
                            default: Console.err("unknown");
                        }
                    }
                } break;
                case "5":
                    Console.info("bye");
                    return;
                default:
                    Console.err("unknown");
            }
        }
    }

    private static void reconcileMaintAuto(Repo repo) {
        ZonedDateTime now = ZonedDateTime.now();
        for (Maint m : repo.maints) {
            if (!m.start().isAfter(now) && m.end().isAfter(now)) {
                // active window -> ensure boat inactive
                repo.boats.computeIfPresent(m.boatId(), (k, b) -> new Boat(b.id(), b.category(), b.name(), b.serial(), false, b.prepMinutes()));
            }
            if (m.end().isBefore(now) && m.autoFlag()) {
                // if wasActive and no overlapping maintenance, reactivate
                boolean overlap = repo.maints.stream().anyMatch(mm -> mm.boatId() == m.boatId() && !mm.equals(m) && Rules.overlaps(mm.start(), mm.end(), ZonedDateTime.now().minusSeconds(1), ZonedDateTime.now().plusSeconds(1)));
                if (!overlap) {
                    repo.boats.computeIfPresent(m.boatId(), (k, b) -> new Boat(b.id(), b.category(), b.name(), b.serial(), m.wasActive(), b.prepMinutes()));
                }
            }
        }
    }
}
