import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/**
 * Notes - a note-taking app.
 * Notes are saved as plain .txt files in ~/.notes
 */
public class CalendarList extends JFrame {
    private static final Path DIR = Paths.get(System.getProperty("user.home"), ".calendarlist");

    private final List<Note> allNotes = new ArrayList<>();
    private final DefaultListModel<Note> model = new DefaultListModel<>();
    private final JList<Note> list = new JList<>(model);
    private final JTextArea editor = new JTextArea();
    private final JTextField search = new JTextField();
    private final Timer saveTimer = new Timer(500, e -> save());

    private Note currentNote;
    private boolean loading;
    private boolean refreshing;


    public CalendarList() {
        super("Notes");
        saveTimer.setRepeats(false);
        buildUi();
        loadNotes();
        refreshList();
        if (!model.isEmpty()) list.setSelectedIndex(0);
        else showNote(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                flushSave();
            }
        });
    }

    /**
     * Loads and sorts all notes into the JList to be grabbed and opened.
     */
    private void loadNotes() {
        try {
            Files.createDirectories(DIR);
            try (Stream<Path> files = Files.list(DIR)) {
                files.filter(p -> p.toString().endsWith(".txt"))
                        .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
                        .forEach(p -> {
                            try {
                                String fileName = p.getFileName().toString();
                                String name = fileName.substring(0, fileName.length() - 4); // strip ".txt"
                                allNotes.add(new Note(p, name, Files.readString(p, StandardCharsets.UTF_8)));
                            } catch (IOException ignored) { }
                        });
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not load notes: " + e.getMessage());
        }
    }

    private void save() {
        if (currentNote == null) return;
        String text = currentNote.getText();
        if (text == null || text.isBlank()) return;
        currentNote.saveNote();
    }

    /**
     * Only saves if the timer isn't running. This prevents
     * constant saves to the file for every keystroke.
     */
    private void flushSave() {
        if (saveTimer.isRunning()) {
            saveTimer.stop();
            save();
        }
    }


    /**
     * @param note Note being shown
     */
    private void showNote(Note note) {
        loading = true;
        editor.setCaretPosition(0);
        editor.setEditable(note != null);
        showClean();
        loading = false;
    }

    /**
     * Creates a new note with the prompted name. Prevents any duplicates from occurring.
     */
    private void newNote() {
        String name = JOptionPane.showInputDialog(this, "Note name:", "New Note",
                JOptionPane.PLAIN_MESSAGE);
        if (name == null) return;
        name = name.strip();
        if (name.isEmpty()) return;
        String safe = name.replaceAll("[\\\\/:*?\"<>|]", "_"); // Removes characters not allowed.
        Path file = DIR.resolve(safe + ".txt");

        if (Files.exists(file)) {
            JOptionPane.showMessageDialog(this, "A note named \"" + name + "\" already exists.");
            return;
        }

        flushSave();
        Note n = new Note(file, name, "");
        allNotes.addFirst(n);
        currentNote = n;
        search.setText("");
        refreshList();
        showNote(currentNote);
        editor.requestFocusInWindow();
    }

    /**
     * Deletes the currently selected note.
     */
    private void deleteNote() {
        if (currentNote == null) return;
        int ok = JOptionPane.showConfirmDialog(this, "Delete this note?", "Delete",
                JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) return;
        saveTimer.stop();
        try {
            Files.deleteIfExists(currentNote.getFile());
        } catch (IOException ignored) { }
        allNotes.remove(currentNote);
        currentNote = null;
        refreshList();
        if (!model.isEmpty()) list.setSelectedIndex(0);
        else showNote(null);
    }

    /**
     * Refreshes the list of notes on the left.
     */
    private void refreshList() {
        refreshing = true;
        String q = search.getText().toLowerCase().trim();
        model.clear();
        for (Note n : allNotes) {
            if (q.isEmpty() || n.getName().toLowerCase().contains(q)) model.addElement(n);
        }
        if (currentNote != null && model.contains(currentNote)) {
            list.setSelectedValue(currentNote, true);
        }
        refreshing = false;
    }

    /**
     * Collects all of the listeners so we don't have to create redundant code for when text gets modified.
     */
    private static DocumentListener simpleListener(Runnable r) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        };
    }

    private void editRaw() {
        String raw = currentNote == null ? "" : currentNote.getText();
        loading = true;
        editor.setText(raw);
        loading = false;
    }

    public void showClean() {
        String reference = currentNote == null ? "" : currentNote.getText();
        String clean = reference;

        int start = -1;
        for (int i = 0; i < reference.length(); i++) {
            if (reference.charAt(i) == '[') {
                start = i;
            } else if (reference.charAt(i) == ']' && start != -1) {
                String token = reference.substring(start, i + 1);
                String[] info = reference.substring(start + 1, i).split(",");  // Info[0] is command Info[1] is id
                if (info.length == 2 && info[0].trim().equals("ToDo")) {
                    Object item = ToDoList.getItem(info[1].trim());
                    if (item != null) {
                        clean = clean.replace(token, item.toString());
                    }
                }
                start = -1;
            }
        }

        loading = true;
        editor.setText(clean);
        editor.setCaretPosition(0);
        loading = false;
    }

    /**
     * UI Builder
     */
    private void buildUi() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(800, 520);
        setLocationRelativeTo(null);

        // Left: search + list + buttons
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || refreshing) return;
            flushSave();
            currentNote = list.getSelectedValue();
            showNote(currentNote);
        });

        search.putClientProperty("JTextField.placeholderText", "Search...");
        search.setToolTipText("Search notes");
        search.getDocument().addDocumentListener(simpleListener(this::refreshList));

        JButton newBtn = new JButton("New");
        JButton delBtn = new JButton("Delete");
        newBtn.addActionListener(e -> newNote());
        delBtn.addActionListener(e -> deleteNote());
        JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
        buttons.add(newBtn);
        buttons.add(delBtn);

        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 4));
        left.add(search, BorderLayout.NORTH);
        left.add(new JScrollPane(list), BorderLayout.CENTER);
        left.add(buttons, BorderLayout.SOUTH);

        editor.setLineWrap(true);
        editor.setWrapStyleWord(true);
        editor.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        editor.setMargin(new Insets(10, 10, 10, 10));
        editor.getDocument().addDocumentListener(simpleListener(() -> {
            if (loading || currentNote == null) return;
            currentNote.setText(editor.getText());
            saveTimer.restart();     // debounce disk writes
        }));

        editor.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                editRaw();
            }

            @Override
            public void focusLost(FocusEvent e) {
                showClean();
            }
        });

        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 8));
        right.add(new JScrollPane(editor), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setDividerLocation(230);
        add(split);
    }

    static void main() {
        SwingUtilities.invokeLater(() -> new CalendarList().setVisible(true));
    }
}