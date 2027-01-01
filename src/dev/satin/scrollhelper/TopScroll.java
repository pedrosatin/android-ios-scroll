package dev.satin.scrollhelper;

// Backward alone is ambiguous on horizontal carousels.
final class TopScroll {
    static final int MAX_PAGES = 15;

    enum Action { STOP, FIRST_ROW, UP, BACKWARD }

    static Action next(int pages, boolean up, boolean backward, boolean horizontal,
            boolean toPosition) {
        if (pages >= MAX_PAGES || (!up && (!backward || horizontal))) return Action.STOP;
        if (pages == 0 && toPosition) return Action.FIRST_ROW;
        return up ? Action.UP : Action.BACKWARD;
    }
}
