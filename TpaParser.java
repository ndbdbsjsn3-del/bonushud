package pl.bonushud;

/** Rozpoznaje na czacie prośbę o teleportację. */
public final class TpaParser {
    public static boolean isRequest(String message) {
        String n = BonusParser.normalize(message);
        if (!n.contains("tpa") && !n.contains("telepor")) return false;
        // to są komunikaty o Twoich własnych prośbach
        if (n.contains("wyslales") || n.contains("wyslano")) return false;
        for (String word : new String[]{"prosb", "prosi", "chce", "wyslal", "tpaccept", "akceptuj", "request"}) {
            if (n.contains(word)) return true;
        }
        return false;
    }
}
