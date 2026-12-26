package za.co.neroland.neroarcade.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What a Champion's Cup says: the game it was won at, and the winner's name <b>only</b> if that player had turned
 * credit on when the cup was handed out. Never a UUID. A sneak-use on a standing cup wipes the name.
 */
public record CupEngraving(String name, String game) {

    public static final CupEngraving BLANK = new CupEngraving("", "");

    private static final int MAX_LENGTH = 48;

    public static final Codec<CupEngraving> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("name", "").forGetter(CupEngraving::name),
            Codec.STRING.optionalFieldOf("game", "").forGetter(CupEngraving::game)).apply(i, CupEngraving::new));

    public CupEngraving {
        name = clean(name);
        game = clean(game);
    }

    private static String clean(String text) {
        StringBuilder out = new StringBuilder();
        text.codePoints().filter(c -> !Character.isISOControl(c) && c != '\u00a7').limit(MAX_LENGTH)
                .forEach(out::appendCodePoint);
        return out.toString().strip();
    }

    public boolean blank() {
        return name.isEmpty() && game.isEmpty();
    }

    public CupEngraving withoutName() {
        return new CupEngraving("", game);
    }
}
