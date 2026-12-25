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
        Rect actions,
        Rect model
) {
    private static final int MARGIN = 5;
    private static final int GAP = 2;
    private static final int MIN_WIDTH = 304;
    private static final int MAX_WIDTH = 440;
    private static final int MAX_HEIGHT = 300;
    /** The least width of the desk beside the model, and what the model takes of the whole width. */
    private static final int BESIDE_MODEL = 340;
    private static final int MODEL_PERCENT = 26;
    private static final int MIN_MODEL = 110;
    private static final int MAX_MODEL = 170;
    private static final int SCREEN_MARGIN = 8;
    private static final int ITEM_OVERLAY_SIDE_RESERVE = 64;
    private static final int TITLE_HEIGHT = 17;
    private static final int STRIP_HEIGHT = 22;
    private static final int TRAY_HEIGHT = 33;
    private static final int RECIPE_HEIGHT = 34;
    private static final int ACTION_HEIGHT = 18;

    public static ProofDeskLayout forViewport(int viewportWidth, int viewportHeight, boolean reserveItemOverlay) {
        int side = reserveItemOverlay ? ITEM_OVERLAY_SIDE_RESERVE * 2 : SCREEN_MARGIN;
        int available = viewportWidth - side;
        int column = Math.clamp(available * MODEL_PERCENT / 100, MIN_MODEL, MAX_MODEL);
        boolean beside = available - column - GAP >= BESIDE_MODEL;
        int extra = beside ? column + GAP : 0;
        int desk = Math.min(viewportWidth - 4, Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, available - extra)));
        int width = desk + extra;
        int height = Math.min(MAX_HEIGHT, viewportHeight - 2);
        int inner = desk - MARGIN * 2;

        Rect title = new Rect(MARGIN, MARGIN, inner + extra, TITLE_HEIGHT);
        Rect strip = new Rect(MARGIN, title.bottom() + GAP, inner, STRIP_HEIGHT);
        Rect actions = new Rect(MARGIN, height - MARGIN - ACTION_HEIGHT, inner, ACTION_HEIGHT);
        Rect recipe = new Rect(MARGIN, actions.y() - GAP - RECIPE_HEIGHT, inner, RECIPE_HEIGHT);
        Rect tray = new Rect(MARGIN, recipe.y() - GAP - TRAY_HEIGHT, inner, TRAY_HEIGHT);
        int boardTop = strip.bottom() + GAP;
        Rect board = new Rect(MARGIN, boardTop, inner, tray.y() - GAP - boardTop);
        Rect model = new Rect(strip.right() + GAP, strip.y(), beside ? column : 0, beside ? actions.bottom() - strip.y() : 0);
        return new ProofDeskLayout(width, height, title, strip, board, tray, recipe, actions, model);
    }

    /** True when the model has its own place. Otherwise it takes that of the board for a while. */
    public boolean besideModel() {
        return model.width() > 0;
    }

    /** The part of the board free for the formula, above its reading. */
    public Rect formula() {
        return new Rect(board.x() + 4, board.y() + 2, board.width() - 8, board.height() - 14);
    }
}
