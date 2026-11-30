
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

    private static final List<Item> items = load();;


    public static boolean addItem(String name, String description) {
        if (description == null || description.isBlank()) {
            return false;
        }
        items.add(new Item(name, description.trim()));
        save();
        return true;
    }

    public static boolean addItem(String name, String description, LocalDate deadline) {
        if (description == null || description.isBlank()) {
            return false;
        }
        items.add(new Item(name, description.trim(), deadline));
        save();
        return true;
    }

    public static boolean removeItem(int index) {
        if (!isValid(index)) return false;
        items.remove(index);
        save();
        return true;
    }

    public static boolean markDone(int index) {
        return setDone(index, true);
    }

    public static boolean markNotDone(int index) {
        return setDone(index, false);
    }

    public static void clear() {
        items.clear();
        save();
    }

    public static List<Item> getItems() {
        return Collections.unmodifiableList(items);
    }

    public static Item getItem(int index) {
        if (!isValid(index)) return null;
        return items.get(index);
    }

    public static Item getItem(String name) {
        for (Item item : items) {
            if (item.getName().equals(name)) return item;
        }
        return null;
    }

    public static int size() {
        return items.size();
    }

    private static boolean setDone(int index, boolean done) {
        if (!isValid(index)) return false;
        items.get(index).done = done;
        save();
        return true;
    }

    private static boolean isValid(int index) {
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

    public static void save() {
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

    public static String getItemList() {
        if (items.isEmpty()) return "(no items)\n";
        String itemString = "";
        for (int i = 0; i < items.size(); i++) {
            itemString = itemString + items.get(i).toString() + "\n";
        }
        return itemString;
    }

    private static class Item implements Serializable {
        private static final long serialVersionUID = 1L;

        private final String name;
        private final String description;
        private boolean done;
        private LocalDate dueBy;

        public Item(String name, String description) {
            this.name = name;
            this.description = description;
        }

        public Item(String name, String description, LocalDate dueBy) {
            this.name = name;
            this.description = description;
            this.dueBy = dueBy;
        }

        public String getName() {
            return name;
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
        ToDoList.addItem("" + java.time.LocalTime.now().withNano(0), "Item added at " + java.time.LocalTime.now().withNano(0));
        if (ToDoList.size() == 1) ToDoList.markDone(0);

        System.out.println("Saved to: " + getFile());
        System.out.println(ToDoList.getItemList());
        System.out.println(ToDoList.getItem(0));
        System.out.println(ToDoList.getItem("14:18:12"));
    }
}