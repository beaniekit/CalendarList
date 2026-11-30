
import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class ToDoList {
    private static final Path DIR =
            Paths.get(System.getProperty("user.home"), ".calendarlists");
    private static final Path FILE = DIR.resolve("todolist.dat");

    private final List<Item> items;

    public ToDoList() {
        items = load();
    }

    public boolean addItem(String description) {
        if (description == null || description.isBlank()) {
            return false;
        }
        items.add(new Item(description.trim()));
        save();
        return true;
    }

    public boolean removeItem(int index) {
        if (!isValid(index)) return false;
        items.remove(index);
        save();
        return true;
    }

    public boolean markDone(int index) {
        return setDone(index, true);
    }

    public boolean markNotDone(int index) {
        return setDone(index, false);
    }

    public void clear() {
        items.clear();
        save();
    }

    public List<Item> getItems() {
        return Collections.unmodifiableList(items);
    }

    public int size() {
        return items.size();
    }

    private boolean setDone(int index, boolean done) {
        if (!isValid(index)) return false;
        items.get(index).done = done;
        save();
        return true;
    }

    private boolean isValid(int index) {
        return index >= 0 && index < items.size();
    }

    private static List<Item> load() {
        try {
            if (!Files.exists(FILE) || Files.size(FILE) == 0) {
                return new ArrayList<>();
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not read " + FILE, e);
        }

        Object data;
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(FILE)))) {
            data = in.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException(FILE + " exists but is not a valid to-do list file " + e);
        }

        if (!(data instanceof List)) {
            throw new RuntimeException(FILE + " does not contain a list of checklist items.");
        }
        List<Item> result = new ArrayList<>();
        for (Object o : (List<?>) data) {
            if (!(o instanceof Item)) {
                throw new RuntimeException(FILE + " contains an entry that is not a checklist item.");
            }
            result.add((Item) o);
        }
        return result;
    }

    public void save() {
        try {
            Files.createDirectories(DIR);
            Path temp = DIR.resolve("todolist.dat.tmp");
            try (ObjectOutputStream out = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(temp)))) {
                out.writeObject(new ArrayList<>(items));
            }
            Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Could not write " + FILE, e);
        }
    }

    public static Path getFile() {
        return FILE;
    }

    @Override
    public String toString() {
        if (items.isEmpty()) return "(no items)\n";
        String itemString = "";
        for (int i = 0; i < items.size(); i++) {
            itemString = itemString + items.get(i).toString() + "\n";
        }
        return itemString;
    }

    private static class Item implements Serializable {
        private static final long serialVersionUID = 1L;

        private final String description;
        private boolean done;
        private LocalDate dueBy;

        public Item(String description) {
            this.description = description;
        }

        public Item(String description, LocalDate dueBy) {
            this.description = description;
            this.dueBy = dueBy;
        }

        public String getDescription() {
            return description;
        }

        public boolean isDone() {
            return done;
        }

        @Override
        public String toString() {
            return (done ? "[x] " : "[ ] ") + (dueBy != null ? dueBy.toString() : "") +  description;
        }
    }

    static void main(String[] args) {
        ToDoList todo = new ToDoList();
        todo.addItem("Item added at " + java.time.LocalTime.now().withNano(0));
        if (todo.size() == 1) todo.markDone(0);

        System.out.println("Saved to: " + getFile());
        System.out.print(todo.toString());
    }
}