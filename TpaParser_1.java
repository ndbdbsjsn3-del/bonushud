package pl.bonushud;

import java.util.regex.Pattern;

/** Rozpoznaje tylko komunikat serwera o prośbie o teleportację. */
public final class TpaParser {
    // musi być na samym początku wiadomości, więc zwykły czat z nickiem z przodu nie pasuje
    private static final Pattern REQUEST =
            Pattern.compile("^gracz \\S+ wyslal prosbe o teleportacje!");

    public static boolean isRequest(String message) {
        String n = BonusParser.normalize(message).replaceAll("\\s+", " ").trim();
        return REQUEST.matcher(n).find();
    }
}
