package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The name of a value that a place knows, and the symbol that chalk makes of it: seven by seven pixels, the same on the left
 * and on the right. The same name always gives the same symbol.
 */
public final class PlaceGlyph {
    /** The most letters of a name, which is only a label. */
    public static final int MOST_LETTERS = 18;
    public static final int SIZE = 7;
    /** Out of these many pixels, the first ones are chalk. */
    private static final int SHARE = 5;
    private static final int FILLED = 2;

    /** Pixels beside each other in one row. */
    public record Row(int x, int y, int length) {
    }

    private PlaceGlyph() {
    }

    /** The name as it is kept: without spaces around it, and without anything that cannot be seen. Empty for no name. */
    public static String clean(String name) {
        String seen = name.codePoints().filter(letter -> !Character.isISOControl(letter) && letter != '\u00A7' && Character.getType(letter) != Character.FORMAT)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString().strip();
        return seen.length() <= MOST_LETTERS ? seen : seen.substring(0, cut(seen)).strip();
    }

    /** The name of the next one of a kind: "Lift", "Lift 2", "Lift 3". It always fits. */
    public static String next(String name) {
        int space = name.lastIndexOf(' ');
        String end = name.substring(space + 1);
        boolean counted = space > 0 && end.matches("[1-9][0-9]{0,3}");
        String number = " " + (counted ? Integer.parseInt(end) + 1 : 2);
        String kind = clean(counted ? name.substring(0, space) : name);
        while (kind.length() + number.length() > MOST_LETTERS) {
            kind = kind.substring(0, kind.offsetByCodePoints(kind.length(), -1));
        }
        return kind.strip() + number;
    }

    /** Never between the two halves of one letter. */
    private static int cut(String name) {
        return Character.isHighSurrogate(name.charAt(MOST_LETTERS - 1)) ? MOST_LETTERS - 1 : MOST_LETTERS;
    }

    /** Large and small letters make no difference. */
    public static boolean same(String one, String other) {
        return key(one).equals(key(other));
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    public static List<Row> rows(String name) {
        int hash = SIZE;
        for (char letter : key(name).toCharArray()) {
            hash = hash * 31 + letter;
        }
        boolean[][] chalk = new boolean[SIZE][SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x <= SIZE / 2; x++) {
                hash = hash * 1103515245 + 12345;
                chalk[y][x] = chalk[y][SIZE - 1 - x] = (hash >>> 16) % SHARE < FILLED;
            }
        }
        chalk[SIZE / 2][SIZE / 2] = true;
        List<Row> rows = new ArrayList<>();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int from = x;
                while (x < SIZE && chalk[y][x]) {
                    x++;
                }
                if (x > from) {
                    rows.add(new Row(from, y, x - from));
                }
            }
        }
        return rows;
    }
}
