package simple.texts;

import java.io.*;
import java.nio.file.Files;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.Properties;

public class Texts {
    private final Properties p = new Properties();

    public enum Lang { EN, NL }

    public Texts(File dir, Lang lang) {
        try {
            if (!dir.exists()) dir.mkdirs();
            File en = new File(dir, "texts_en.properties");
            File nl = new File(dir, "texts_nl.properties");
            if (!en.exists()) writeDefaultEn(en);
            if (!nl.exists()) writeDefaultNl(nl);
            File chosen = lang == Lang.NL ? nl : en;
            try (Reader r = Files.newBufferedReader(chosen.toPath())) { p.load(r); }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void writeDefaultEn(File f) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            pw.println("menu.title=Boat Rental CLI");
            pw.println("menu.signin=Sign in");
            pw.println("menu.signup=Sign up");
            pw.println("menu.browse=Browse availability");
            pw.println("menu.listbook=List bookings");
            pw.println("menu.exit=Exit");
        }
    }

    private void writeDefaultNl(File f) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            pw.println("menu.title=Boot Verhuur CLI");
            pw.println("menu.signin=Inloggen");
            pw.println("menu.signup=Registreren");
            pw.println("menu.browse=Beschikbaarheid zoeken");
            pw.println("menu.listbook=Reserveringen");
            pw.println("menu.exit=Afsluiten");
        }
    }

    public String t(String key, Object... args) {
        String v = p.getProperty(key, key);
        if (args == null || args.length == 0) return v;
        return MessageFormat.format(v, args);
    }
}
