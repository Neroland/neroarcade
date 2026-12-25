package za.co.neroland.neroarcade.tournament;

import java.util.Locale;

/** The desk screen's one line: what to do next, or why a button did nothing. Synced by ordinal. */
public enum DeskStatus {
    NONE,
    DISABLED,
    NO_BUS,
    NO_CARTRIDGE,
    UNREADABLE,
    HOT_SEAT,
    WRONG_SEATS,
    NO_CABINET,
    OTHER_GAME,
    NEED_SEATS,
    POT_UNFUNDED,
    TOO_FEW,
    FULL,
    NOT_ORGANISER,
    CANCELLED,
    HOST_LOST;

    public String langKey() {
        return "neroarcade.tournament.status." + name().toLowerCase(Locale.ROOT);
    }

    public static DeskStatus of(int ordinal) {
        return ordinal < 0 || ordinal >= values().length ? NONE : values()[ordinal];
    }
}
