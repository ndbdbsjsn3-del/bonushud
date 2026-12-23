package pl.bonushud;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Czyta tekst hologramu z topką. */
public final class TopParser {
    private static final Pattern ROW =
            Pattern.compile("(?m)^[^#\\n]{0,3}#(\\d{1,4})\\s+([A-Za-z0-9_.]{3,16})(?![A-Za-z0-9_])");

    /** @return nazwa topki z nagłówka albo null */
    public static String category(String text) {
        String n = BonusParser.normalize(text);
        if (n.contains("ranking elo") || n.matches("(?s).*\\d\\s*elo\\b.*#.*|(?s).*#\\d.*\\d\\s*elo\\b.*")) return "ELO";
        if (!n.contains("topka")) return null;
        if (n.contains("zabojst")) return "Zabójstwa";
        if (n.contains("monet")) return "Monety";
        if (n.contains("czas")) return "Czas gry";
        if (n.contains("blok")) return "Bloki";
        return null;
    }

    /** @return nick (małymi literami) i miejsce */
    public static Map<String, Integer> rows(String text) {
        Map<String, Integer> rows = new LinkedHashMap<>();
        Matcher m = ROW.matcher(text.replaceAll("§.", ""));
        while (m.find()) rows.put(m.group(2).toLowerCase(), Integer.parseInt(m.group(1)));
        return rows;
    }
}
