package pl.bonushud;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Szuka w opisie przedmiotu linijki z bonusem i zwraca procent. */
public final class BonusParser {
    private static final String SMALL = "ᴀʙᴄᴅᴇꜰғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ";
    private static final String PLAIN = "abcdeffghijklmnopqrstuvwyz";
    private static final Pattern PERCENT = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*%");

    private static final Pattern KILLS = Pattern.compile("zabojstw\\s*:\\s*(\\d+)");

    static String normalize(String s) {
        s = s.replaceAll("§.", "");
        StringBuilder out = new StringBuilder();
        for (char c : s.toCharArray()) {
            int i = SMALL.indexOf(c);
            char x = i >= 0 ? PLAIN.charAt(i) : Character.toLowerCase(c);
            int pl = "ąćęłńóśźż".indexOf(x);
            out.append(pl >= 0 ? "acelnoszz".charAt(pl) : x);
        }
        return out.toString();
    }

    /** @return np. "51%" albo null, gdy miecz nie ma bonusu */
    public static String find(List<String> lines) {
        for (int i = 0; i < lines.size(); i++) {
            String n = normalize(lines.get(i));
            if (!isBonus(n)) continue;
            Matcher m = PERCENT.matcher(n);
            if (m.find()) return m.group(1) + "%";
            // procent przeniesiony do następnej linijki
            if (i + 1 < lines.size()) {
                m = PERCENT.matcher(normalize(lines.get(i + 1)));
                if (m.find()) return m.group(1) + "%";
            }
        }
        return null;
    }

    /** @return liczba zabójstw z opisu (np. Excalibur) albo null */
    public static String kills(List<String> lines) {
        for (String line : lines) {
            Matcher m = KILLS.matcher(normalize(line));
            if (m.find()) return m.group(1);
        }
        return null;
    }

    /** Czy opis wygląda na przedmiot eventowy. */
    public static boolean isEvent(List<String> lines) {
        for (String line : lines) {
            String n = normalize(line);
            if (n.contains("wydarzeni") || n.contains("eventow")) return true;
        }
        return false;
    }

    private static boolean isBonus(String n) {
        String k = n.replace(" ", "");
        return k.contains("obra") && (k.contains("bonus") || k.contains("dodatkow"));
    }
}
