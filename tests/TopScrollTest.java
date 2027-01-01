package dev.satin.scrollhelper;

import static dev.satin.scrollhelper.TopScroll.Action.*;

public class TopScrollTest {
    public static void main(String[] args) {
        assert TopScroll.next(0, false, false, false, false) == STOP;
        assert TopScroll.next(0, false, false, false, true) == STOP;
        assert TopScroll.next(0, false, true, true, true) == STOP;
        assert TopScroll.next(0, true, true, false, true) == FIRST_ROW;
        assert TopScroll.next(0, true, true, false, false) == UP;
        assert TopScroll.next(1, false, true, false, false) == BACKWARD;
        assert TopScroll.next(2, false, false, false, false) == STOP;
        assert TopScroll.next(TopScroll.MAX_PAGES, true, true, false, false) == STOP;
        System.out.println("TopScrollTest OK");
    }
}
