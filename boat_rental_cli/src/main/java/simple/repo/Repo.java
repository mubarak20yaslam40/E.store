package simple.repo;

import simple.model.*;

import java.io.*;
import java.nio.file.Files;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * CSV-backed repository. Provides in-memory collections and read/write helpers.
 * This is a simplified but functional implementation of the spec.
 */
public class Repo {
    private final File dir;
    public final Map<Long, User> users = new LinkedHashMap<>();
    public final Map<String, Category> categories = new LinkedHashMap<>();
    public final Map<Long, Boat> boats = new LinkedHashMap<>();
    public final List<Booking> bookings = new ArrayList<>();
    public final List<Maint> maints = new ArrayList<>();
    public final Map<DayOfWeek, Map<String, Integer>> pricesByDay = new EnumMap<>(DayOfWeek.class);
    public final Map<DayType, Map<String, Integer>> pricesFallback = new EnumMap<>(DayType.class);
    public final Map<DayOfWeek, Hours> hours = new EnumMap<>(DayOfWeek.class);

    private final AtomicLong userSeq = new AtomicLong(1);
    private final AtomicLong boatSeq = new AtomicLong(1);
    private final AtomicLong bookingSeq = new AtomicLong(1);
    private final AtomicLong maintSeq = new AtomicLong(1);

    public Repo(File dir) throws IOException {
        this.dir = dir;
        if (!dir.exists()) dir.mkdirs();
        initIfMissing();
        loadAll();
    }

    private void initIfMissing() throws IOException {
        // categories
        File f = new File(dir, "categories.csv");
        if (!f.exists()) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
                pw.println("code,name_en,name_nl,cap_min,cap_max");
                pw.println("CANOE,Canoe,Kano,1,2");
                pw.println("YACHT,Yacht,Jacht,1,8");
            }
        }

        // boats
        File b = new File(dir, "boats.csv");
        if (!b.exists()) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(b))) {
                pw.println("id,category,name,serial,active,prep_minutes");
                pw.println("1,CANOE,Canoe A,CA-001,true,10");
                pw.println("2,CANOE,Canoe B,CA-002,true,10");
                pw.println("3,YACHT,Yacht X,YX-100,true,60");
            }
        }

        // users
        File u = new File(dir, "users.csv");
        if (!u.exists()) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(u))) {
                pw.println("id,username,email,pass,role,dob");
                pw.println("1,admin,admin@example.com,admin,ADMIN,1980-01-01");
                pw.println("2,alice,alice@example.com,pass,CUSTOMER,1990-05-05");
            }
        }

        // bookings
        File bk = new File(dir, "bookings.csv");
        if (!bk.exists()) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(bk))) {
                pw.println("id,user_id,boat_id,start,end,status,price_cents");
            }
        }

        // maintenance
        File m = new File(dir, "maintenance.csv");
        if (!m.exists()) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(m))) {
                pw.println("id,boat_id,start_ts,end_ts,auto_flag,was_active,note");
            }
        }

        // operating hours
        File oh = new File(dir, "operating_hours.csv");
        if (!oh.exists()) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(oh))) {
                pw.println("day_of_week,open,close");
                pw.println("MONDAY,09:00,17:00");
                pw.println("TUESDAY,09:00,17:00");
                pw.println("WEDNESDAY,09:00,17:00");
                pw.println("THURSDAY,09:00,17:00");
                pw.println("FRIDAY,09:00,17:00");
                pw.println("SATURDAY,09:00,17:00");
                pw.println("SUNDAY,09:00,17:00");
            }
        }

        // pricing by day
        File pd = new File(dir, "pricing_by_day.csv");
        if (!pd.exists()) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(pd))) {
                pw.println("day_of_week,category,rate_cents");
            }
        }

        // fallback pricing
        File pf = new File(dir, "pricing.csv");
        if (!pf.exists()) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(pf))) {
                pw.println("day_type,category,rate_cents");
                pw.println("WEEKDAY,CANOE,1000");
                pw.println("WEEKEND,CANOE,1500");
                pw.println("WEEKDAY,YACHT,5000");
                pw.println("WEEKEND,YACHT,7000");
            }
        }
    }

    private void loadAll() throws IOException {
        loadCategories();
        loadBoats();
        loadUsers();
        loadBookings();
        loadMaints();
        loadHours();
        loadPricingByDay();
        loadFallbackPricing();
    }

    private void loadCategories() throws IOException {
        File f = new File(dir, "categories.csv");
        try (BufferedReader br = Files.newBufferedReader(f.toPath())) {
            String line = br.readLine(); // header
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] cols = line.split(",");
                Category c = new Category(cols[0], cols[1], cols[2], Integer.parseInt(cols[3]), Integer.parseInt(cols[4]));
                categories.put(c.code(), c);
            }
        }
    }

    private void loadBoats() throws IOException {
        File f = new File(dir, "boats.csv");
        try (BufferedReader br = Files.newBufferedReader(f.toPath())) {
            String line = br.readLine(); // header
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] cols = line.split(",");
                long id = Long.parseLong(cols[0]);
                Boat b = new Boat(id, cols[1], cols[2], cols[3], Boolean.parseBoolean(cols[4]), Integer.parseInt(cols[5]));
                boats.put(id, b);
                boatSeq.updateAndGet(x -> Math.max(x, id + 1));
            }
        }
    }

    private void loadUsers() throws IOException {
        File f = new File(dir, "users.csv");
        try (BufferedReader br = Files.newBufferedReader(f.toPath())) {
            String line = br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] c = line.split(",");
                long id = Long.parseLong(c[0]);
                Role role = Role.valueOf(c[4]);
                LocalDate dob = LocalDate.parse(c[5]);
                User u = new User(id, c[1], c[2], c[3], role, dob);
                users.put(id, u);
                userSeq.updateAndGet(x -> Math.max(x, id + 1));
            }
        }
    }

    private void loadBookings() throws IOException {
        File f = new File(dir, "bookings.csv");
        try (BufferedReader br = Files.newBufferedReader(f.toPath())) {
            String line = br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] c = line.split(",");
                if (c.length < 7) continue;
                long id = Long.parseLong(c[0]);
                long uid = Long.parseLong(c[1]);
                long bid = Long.parseLong(c[2]);
                ZonedDateTime s = ZonedDateTime.parse(c[3]);
                ZonedDateTime e = ZonedDateTime.parse(c[4]);
                Status st = Status.valueOf(c[5]);
                int price = Integer.parseInt(c[6]);
                Booking bk = new Booking(id, uid, bid, s, e, st, price);
                bookings.add(bk);
                bookingSeq.updateAndGet(x -> Math.max(x, id + 1));
            }
        }
    }

    private void loadMaints() throws IOException {
        File f = new File(dir, "maintenance.csv");
        try (BufferedReader br = Files.newBufferedReader(f.toPath())) {
            String line = br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] c = line.split(",", -1);
                long id = Long.parseLong(c[0]);
                long boatId = Long.parseLong(c[1]);
                ZonedDateTime s = ZonedDateTime.parse(c[2]);
                ZonedDateTime e = ZonedDateTime.parse(c[3]);
                boolean auto = Boolean.parseBoolean(c[4]);
                boolean wasActive = Boolean.parseBoolean(c[5]);
                String note = c.length > 6 ? c[6] : "";
                Maint m = new Maint(id, boatId, s, e, auto, wasActive, note);
                maints.add(m);
                maintSeq.updateAndGet(x -> Math.max(x, id + 1));
            }
        }
    }

    private void loadHours() throws IOException {
        File f = new File(dir, "operating_hours.csv");
        try (BufferedReader br = Files.newBufferedReader(f.toPath())) {
            String line = br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] c = line.split(",");
                DayOfWeek d = DayOfWeek.valueOf(c[0]);
                LocalTime open = LocalTime.parse(c[1]);
                LocalTime close = LocalTime.parse(c[2]);
                hours.put(d, new Hours(d, open, close));
            }
        }
    }

    private void loadPricingByDay() throws IOException {
        File f = new File(dir, "pricing_by_day.csv");
        try (BufferedReader br = Files.newBufferedReader(f.toPath())) {
            String line = br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] c = line.split(",");
                DayOfWeek d = DayOfWeek.valueOf(c[0]);
                String cat = c[1];
                int cents = Integer.parseInt(c[2]);
                pricesByDay.computeIfAbsent(d, k -> new HashMap<>()).put(cat, cents);
            }
        }
    }

    private void loadFallbackPricing() throws IOException {
        File f = new File(dir, "pricing.csv");
        try (BufferedReader br = Files.newBufferedReader(f.toPath())) {
            String line = br.readLine();
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] c = line.split(",");
                DayType dt = DayType.valueOf(c[0]);
                String cat = c[1];
                int cents = Integer.parseInt(c[2]);
                pricesFallback.computeIfAbsent(dt, k -> new HashMap<>()).put(cat, cents);
            }
        }
    }

    // --- public CRUD and helpers ---

    public boolean usernameExists(String username) {
        return users.values().stream().anyMatch(u -> u.username().equalsIgnoreCase(username));
    }

    public Optional<User> userByLogin(String key) { return findUserByUsernameOrEmail(key); }

    public Optional<User> findUserByUsernameOrEmail(String key) {
        return users.values().stream().filter(u -> u.username().equalsIgnoreCase(key) || u.email().equalsIgnoreCase(key)).findFirst();
    }

    public User saveUser(String username, String email, String pass, Role role, LocalDate dob) throws IOException {
        long id = userSeq.getAndIncrement();
        User u = new User(id, username, email, pass, role, dob);
        users.put(id, u);
        try (PrintWriter pw = new PrintWriter(new FileWriter(new File(dir, "users.csv"), true))) {
            pw.printf("%d,%s,%s,%s,%s,%s\n", id, username, email, pass, role.name(), dob.toString());
        }
        return u;
    }

    public Category saveCategory(Category c) throws IOException {
        categories.put(c.code(), c);
        rewriteCategories();
        return c;
    }

    private void rewriteCategories() throws IOException {
        File f = new File(dir, "categories.csv");
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            pw.println("code,name_en,name_nl,cap_min,cap_max");
            for (Category c : categories.values()) {
                pw.printf("%s,%s,%s,%d,%d\n", c.code(), c.nameEn(), c.nameNl(), c.capMin(), c.capMax());
            }
        }
    }

    public boolean deleteCategoryGuarded(String code) throws IOException {
        // refuse if referenced by boats or pricing
        boolean usedByBoat = boats.values().stream().anyMatch(b -> b.category().equalsIgnoreCase(code));
        boolean usedByPrice = pricesByDay.values().stream().anyMatch(m -> m.containsKey(code)) || pricesFallback.values().stream().anyMatch(m -> m.containsKey(code));
        if (usedByBoat || usedByPrice) return false;
        categories.remove(code);
        rewriteCategories();
        return true;
    }

    public Boat addBoat(String category, String name, String serial, boolean active, int prepMinutes) throws IOException {
        long id = boatSeq.getAndIncrement();
        Boat b = new Boat(id, category, name, serial, active, prepMinutes);
        boats.put(id, b);
        try (PrintWriter pw = new PrintWriter(new FileWriter(new File(dir, "boats.csv"), true))) {
            pw.printf("%d,%s,%s,%s,%b,%d\n", id, category, name, serial, active, prepMinutes);
        }
        return b;
    }

    public Boat updateBoat(Boat updated) throws IOException {
        boats.put(updated.id(), updated);
        rewriteBoats();
        return updated;
    }

    private void rewriteBoats() throws IOException {
        File f = new File(dir, "boats.csv");
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            pw.println("id,category,name,serial,active,prep_minutes");
            for (Boat b : boats.values()) {
                pw.printf("%d,%s,%s,%s,%b,%d\n", b.id(), b.category(), b.name(), b.serial(), b.active(), b.prepMinutes());
            }
        }
    }

    public List<Boat> activeByCategory(String category) {
        List<Boat> out = new ArrayList<>();
        for (Boat b : boats.values()) if (b.category().equalsIgnoreCase(category) && b.active()) out.add(b);
        return out;
    }

    public Optional<Boat> findBoat(long id) { return Optional.ofNullable(boats.get(id)); }

    public Booking saveBooking(long userId, long boatId, ZonedDateTime s, ZonedDateTime e, int priceCents) throws IOException {
        long id = bookingSeq.getAndIncrement();
        Booking bk = new Booking(id, userId, boatId, s, e, Status.CONFIRMED, priceCents);
        bookings.add(bk);
        try (PrintWriter pw = new PrintWriter(new FileWriter(new File(dir, "bookings.csv"), true))) {
            pw.printf("%d,%d,%d,%s,%s,%s,%d\n", id, userId, boatId, s.toString(), e.toString(), bk.status().name(), priceCents);
        }
        return bk;
    }

    // maintenance
    public Maint saveMaint(long boatId, ZonedDateTime s, ZonedDateTime e, boolean autoFlag, boolean wasActive, String note) throws IOException {
        long id = maintSeq.getAndIncrement();
        Maint m = new Maint(id, boatId, s, e, autoFlag, wasActive, note);
        maints.add(m);
        try (PrintWriter pw = new PrintWriter(new FileWriter(new File(dir, "maintenance.csv"), true))) {
            pw.printf("%d,%d,%s,%s,%b,%b,%s\n", id, boatId, s.toString(), e.toString(), autoFlag, wasActive, note == null ? "" : note);
        }
        return m;
    }

    public boolean deleteMaint(long id) throws IOException {
        boolean removed = maints.removeIf(m -> m.id() == id);
        if (removed) rewriteMaints();
        return removed;
    }

    private void rewriteMaints() throws IOException {
        File f = new File(dir, "maintenance.csv");
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            pw.println("id,boat_id,start_ts,end_ts,auto_flag,was_active,note");
            for (Maint m : maints) {
                pw.printf("%d,%d,%s,%s,%b,%b,%s\n", m.id(), m.boatId(), m.start().toString(), m.end().toString(), m.autoFlag(), m.wasActive(), m.note() == null ? "" : m.note());
            }
        }
    }

    // pricing & hours
    public void setDayPrice(DayOfWeek day, String category, int cents) throws IOException {
        pricesByDay.computeIfAbsent(day, k -> new HashMap<>()).put(category, cents);
        rewritePricingByDay();
    }

    public Integer getRateByDay(DayOfWeek day, String category) {
        Map<String, Integer> m = pricesByDay.get(day);
        if (m != null && m.containsKey(category)) return m.get(category);
        return null;
    }

    private void rewritePricingByDay() throws IOException {
        File f = new File(dir, "pricing_by_day.csv");
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            pw.println("day_of_week,category,rate_cents");
            for (DayOfWeek d : pricesByDay.keySet()) {
                for (Map.Entry<String, Integer> e : pricesByDay.get(d).entrySet()) {
                    pw.printf("%s,%s,%d\n", d.name(), e.getKey(), e.getValue());
                }
            }
        }
    }

    public void setFallbackPrice(DayType type, String category, int cents) throws IOException {
        pricesFallback.computeIfAbsent(type, k -> new HashMap<>()).put(category, cents);
        rewriteFallbackPricing();
    }

    public Integer getFallbackRate(DayType type, String category) {
        Map<String, Integer> m = pricesFallback.get(type);
        if (m != null) return m.get(category);
        return null;
    }

    private void rewriteFallbackPricing() throws IOException {
        File f = new File(dir, "pricing.csv");
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            pw.println("day_type,category,rate_cents");
            for (DayType dt : pricesFallback.keySet()) {
                for (var e : pricesFallback.get(dt).entrySet()) pw.printf("%s,%s,%d\n", dt.name(), e.getKey(), e.getValue());
            }
        }
    }

    public void saveHours() throws IOException {
        File f = new File(dir, "operating_hours.csv");
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            pw.println("day_of_week,open,close");
            for (DayOfWeek d : hours.keySet()) {
                Hours h = hours.get(d);
                pw.printf("%s,%s,%s\n", d.name(), h.open().toString(), h.close().toString());
            }
        }
    }

    // helpers
    public Collection<Boat> allBoats() { return boats.values(); }

    public List<Booking> bookingsForBoat(long boatId) {
        List<Booking> out = new ArrayList<>();
        for (Booking b : bookings) if (b.boatId() == boatId) out.add(b);
        return out;
    }
}
