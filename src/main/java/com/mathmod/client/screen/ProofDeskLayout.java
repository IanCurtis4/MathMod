package com.mathmod.client.screen;

import com.mathmod.client.screen.ProgrammerLayout.Rect;

/** Places the parts of the Proof Desk, relative to its top left corner. */
public record ProofDeskLayout(
        int width,
        int height,
        Rect title,
        Rect strip,
        Rect board,
        Rect tray,
        Rect recipe,
        Rect actions
) {
    private static final int MARGIN = 5;
    private static final int GAP = 2;
    private static final int MIN_WIDTH = 304;
    private static final int MAX_WIDTH = 440;
    private static final int MAX_HEIGHT = 300;
    private static final int SCREEN_MARGIN = 8;
    private static final int ITEM_OVERLAY_SIDE_RESERVE = 64;
    private static final int TITLE_HEIGHT = 17;
    private static final int STRIP_HEIGHT = 22;
    private static final int TRAY_HEIGHT = 33;
    private static final int RECIPE_HEIGHT = 34;
    private static final int ACTION_HEIGHT = 18;

    public static ProofDeskLayout forViewport(int viewportWidth, int viewportHeight, boolean reserveItemOverlay) {
        int side = reserveItemOverlay ? ITEM_OVERLAY_SIDE_RESERVE * 2 : SCREEN_MARGIN;
        int width = Math.min(viewportWidth - 4, Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, viewportWidth - side)));
        int height = Math.min(MAX_HEIGHT, viewportHeight - 2);
        int inner = width - MARGIN * 2;

        Rect title = new Rect(MARGIN, MARGIN, inner, TITLE_HEIGHT);
        Rect strip = new Rect(MARGIN, title.bottom() + GAP, inner, STRIP_HEIGHT);
        Rect actions = new Rect(MARGIN, height - MARGIN - ACTION_HEIGHT, inner, ACTION_HEIGHT);
        Rect recipe = new Rect(MARGIN, actions.y() - GAP - RECIPE_HEIGHT, inner, RECIPE_HEIGHT);
        Rect tray = new Rect(MARGIN, recipe.y() - GAP - TRAY_HEIGHT, inner, TRAY_HEIGHT);
        int boardTop = strip.bottom() + GAP;
        Rect board = new Rect(MARGIN, boardTop, inner, tray.y() - GAP - boardTop);
        return new ProofDeskLayout(width, height, title, strip, board, tray, recipe, actions);
    }

    /** The part of the board free for the formula, above its reading. */
    public Rect formula() {
        return new Rect(board.x() + 4, board.y() + 2, board.width() - 8, board.height() - 14);
    }
}
