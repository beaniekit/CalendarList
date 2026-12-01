import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultCaret;
import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Draws every todolist with a due date
 */
public class Timeline extends JScrollPane {
    private static final int PAST_DAYS = 30;     // days listed before today
    private static final int FUTURE_DAYS = 30;   // days listed after today
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM");

    private final JTextArea text = new JTextArea();
    private int todayOffset;

    public Timeline() {
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        text.setMargin(new Insets(10, 10, 10, 10));
        ((DefaultCaret) text.getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE); // for the scrolling
        setViewportView(text);
        reload();
    }

    /** Rebuilds the text from the todos */
    public void reload() {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(PAST_DAYS);
        LocalDate end = today.plusDays(FUTURE_DAYS);

        for (ToDoList.Item item : ToDoList.getItems()) {
            LocalDate due = item.getDueBy();
            if (due == null) continue;
            if (due.isBefore(start)) start = due;
            if (due.isAfter(end)) end = due;
        }

        String result = "";
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            boolean isToday = day.equals(today);
            if (isToday) todayOffset = result.length();

            result += label(day, today) + (isToday ? " (Today)" : "") + "\n";
            for (ToDoList.Item item : ToDoList.getItems()) {
                if (day.equals(item.getDueBy())) {
                    result += "  " + (item.isDone() ? "[x] " : "[ ] ") + item.getName() + "\n";
                }
            }
        }

        Point pos = getViewport().getViewPosition();
        text.setText(result);
        SwingUtilities.invokeLater(() -> getViewport().setViewPosition(pos));
    }

    /** Scrolls so today's heading sits in the middle of the view. Call once the panel is visible. */
    public void centerOnToday() {
        validate();
        try {
            Rectangle2D box = text.modelToView2D(todayOffset);
            if (box == null) return;
            Rectangle r = box.getBounds();
            int viewH = getViewport().getHeight();
            int y = r.y - (viewH - r.height) / 2;
            int maxY = Math.max(0, text.getHeight() - viewH);
            getViewport().setViewPosition(new Point(0, Math.max(0, Math.min(y, maxY))));
        } catch (BadLocationException ignored) { }
    }

    /** "December 1st", plus the year if it isn't the current one. */
    private static String label(LocalDate d, LocalDate today) {
        int n = d.getDayOfMonth();
        String suffix = (n >= 11 && n <= 13) ? "th" : switch (n % 10) {
            case 1 -> "st";
            case 2 -> "nd";
            case 3 -> "rd";
            default -> "th";
        };
        String year = d.getYear() == today.getYear() ? "" : ", " + d.getYear();
        return MONTH.format(d) + " " + n + suffix + year;

    }
}