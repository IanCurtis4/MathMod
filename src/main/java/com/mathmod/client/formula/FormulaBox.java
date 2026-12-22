package com.mathmod.client.formula;

import java.util.List;

/** One piece of a drawn formula. Pure data: sizes come from {@link FormulaLayout}. */
public sealed interface FormulaBox {
    record Glyph(FormulaGlyph glyph, int scale) implements FormulaBox {
    }

    /** A 16x16 icon by texture path. */
    record Icon(String texture) implements FormulaBox {
    }

    /** A number or short literal; {@code muted} marks an empty axis. */
    record Text(String text, boolean muted) implements FormulaBox {
    }

    /** Translated one-line name under a part. */
    record Caption(String translationKey) implements FormulaBox {
    }

    record Beam(int width) implements FormulaBox {
    }

    record Row(List<FormulaBox> children, int gap) implements FormulaBox {
        public Row {
            children = List.copyOf(children);
        }
    }

    record Column(List<FormulaBox> children, int gap) implements FormulaBox {
        public Column {
            children = List.copyOf(children);
        }
    }

    /** The two broken pillars that hold the three axes of a vector. */
    record Pillars(FormulaBox child) implements FormulaBox {
    }

    /** A framed piece with the costs it causes. {@code key} is a node id, or a slot when {@code empty}. */
    record Term(String key, FormulaBox child, List<Cost> costs, boolean empty) implements FormulaBox {
        public Term {
            costs = List.copyOf(costs);
        }
    }

    /** {@code source} is a quantity id or {@code item:<selector>}. */
    record Cost(String source, int amount) {
    }

    static Row row(int gap, FormulaBox... children) {
        return new Row(List.of(children), gap);
    }

    static Column column(int gap, FormulaBox... children) {
        return new Column(List.of(children), gap);
    }
}
