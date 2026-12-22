package pl.bonushud;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Szuka w opisie przedmiotu linijki z bonusem i zwraca procent. */
public final class BonusParser {
    private static final String SMALL = "ᴀʙᴄᴅᴇꜰғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ";
    private static final String PLAIN = "abcdeffghijklmnopqrstuvwyz";
    private static final Pattern PERCENT = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*%");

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
    public static String find(List<String> lines, String keyword) {
        String key = normalize(keyword).replace(" ", "");
        if (key.isEmpty()) return null;
        for (String line : lines) {
            String n = normalize(line);
            if (!n.replace(" ", "").contains(key)) continue;
            Matcher m = PERCENT.matcher(n);
            if (m.find()) return m.group(1) + "%";
        }
        return null;
    }
}
