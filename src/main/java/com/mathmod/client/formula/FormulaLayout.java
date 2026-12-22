package com.mathmod.client.formula;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;

/** Measured formula: every visible piece with its position, parents before children. */
public record FormulaLayout(List<Placed> pieces, int width, int height) {
    public static final int ICON = 16;
    public static final int TEXT_HEIGHT = 9;
    public static final int COST_WIDTH = 18;
    private static final int TERM_PADDING = 3;
    private static final int COST_GAP = 2;
    private static final int PILLAR = 5;
    private static final int EMPTY_SIZE = 30;

    public record Placed(FormulaBox box, int x, int y, int width, int height) {
        public boolean contains(double pointX, double pointY) {
            return pointX >= x && pointX < x + width && pointY >= y && pointY < y + height;
        }
    }

    public FormulaLayout {
        pieces = List.copyOf(pieces);
    }

    /** @param textWidth width of a literal; @param captionWidth width of a translated caption */
    public static FormulaLayout of(FormulaBox root, ToIntFunction<String> textWidth, ToIntFunction<String> captionWidth) {
        Measurer measurer = new Measurer(textWidth, captionWidth);
        Size size = measurer.size(root);
        List<Placed> pieces = new ArrayList<>();
        measurer.place(root, 0, 0, size, pieces);
        return new FormulaLayout(pieces, size.width(), size.height());
    }

    public List<Placed> terms() {
        return pieces.stream().filter(piece -> piece.box() instanceof FormulaBox.Term).toList();
    }

    /** The innermost piece of that kind under the point. */
    public Optional<Placed> at(double x, double y) {
        for (int index = pieces.size() - 1; index >= 0; index--) {
            Placed piece = pieces.get(index);
            boolean container = piece.box() instanceof FormulaBox.Row || piece.box() instanceof FormulaBox.Column
                    || piece.box() instanceof FormulaBox.Pillars;
            if (!container && piece.contains(x, y)) {
                return Optional.of(piece);
            }
        }
        return Optional.empty();
    }

    public static int costX(Placed term, int index) {
        FormulaBox.Term box = (FormulaBox.Term) term.box();
        return term.x() + term.width() - TERM_PADDING - (box.costs().size() - index) * (COST_WIDTH + COST_GAP) + COST_GAP;
    }

    private record Size(int width, int height) {
    }

    private record Measurer(ToIntFunction<String> textWidth, ToIntFunction<String> captionWidth) {
        private Size size(FormulaBox box) {
            return switch (box) {
                case FormulaBox.Glyph glyph ->
                        new Size(glyph.glyph().width() * glyph.scale(), glyph.glyph().height() * glyph.scale());
                case FormulaBox.Icon ignored -> new Size(ICON, ICON);
                case FormulaBox.Text text -> new Size(textWidth.applyAsInt(text.text()), TEXT_HEIGHT);
                case FormulaBox.Caption caption -> new Size(captionWidth.applyAsInt(caption.translationKey()), TEXT_HEIGHT);
                case FormulaBox.Beam beam -> new Size(beam.width(), 2);
                case FormulaBox.Row row -> {
                    int width = Math.max(0, row.children().size() - 1) * row.gap();
                    int height = 0;
                    for (FormulaBox child : row.children()) {
                        Size size = size(child);
                        width += size.width();
                        height = Math.max(height, size.height());
                    }
                    yield new Size(width, height);
                }
                case FormulaBox.Column column -> {
                    int width = 0;
                    int height = Math.max(0, column.children().size() - 1) * column.gap();
                    for (FormulaBox child : column.children()) {
                        Size size = size(child);
                        width = Math.max(width, size.width());
                        height += size.height();
                    }
                    yield new Size(width, height);
                }
                case FormulaBox.Pillars pillars -> {
                    Size size = size(pillars.child());
                    yield new Size(size.width() + PILLAR * 2, size.height() + 4);
                }
                case FormulaBox.Term term -> {
                    if (term.empty()) {
                        yield new Size(EMPTY_SIZE, EMPTY_SIZE);
                    }
                    Size size = size(term.child());
                    int height = term.costs().isEmpty() ? size.height() : Math.max(size.height(), ICON);
                    yield new Size(size.width() + term.costs().size() * (COST_WIDTH + COST_GAP) + TERM_PADDING * 2,
                            height + TERM_PADDING * 2);
                }
            };
        }

        private void place(FormulaBox box, int x, int y, Size size, List<Placed> pieces) {
            pieces.add(new Placed(box, x, y, size.width(), size.height()));
            switch (box) {
                case FormulaBox.Row row -> {
                    int cursor = x;
                    for (FormulaBox child : row.children()) {
                        Size childSize = size(child);
                        place(child, cursor, y + (size.height() - childSize.height()) / 2, childSize, pieces);
                        cursor += childSize.width() + row.gap();
                    }
                }
                case FormulaBox.Column column -> {
                    int cursor = y;
                    for (FormulaBox child : column.children()) {
                        Size childSize = size(child);
                        place(child, x + (size.width() - childSize.width()) / 2, cursor, childSize, pieces);
                        cursor += childSize.height() + column.gap();
                    }
                }
                case FormulaBox.Pillars pillars -> place(pillars.child(), x + PILLAR, y + 2, size(pillars.child()), pieces);
                case FormulaBox.Term term -> {
                    if (!term.empty()) {
                        Size childSize = size(term.child());
                        place(term.child(), x + TERM_PADDING, y + (size.height() - childSize.height()) / 2, childSize, pieces);
                    }
                }
                default -> {
                }
            }
        }
    }
}
