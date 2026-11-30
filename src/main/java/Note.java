import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class Note {
    private final Path file;
    private String name;
    private String text;

    public Note(Path file, String name, String text) {
        this.file = file;
        this.name = name;
        this.text = text;
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            if (Files.notExists(file)) {
                Files.writeString(file, text, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create " + file, e);
        }
    }

    public Path getFile() {
        return file;
    }
    public String getName() {
        return name;
    }
    public String getText() {
        return text;
    }

    public boolean saveNote() {
        try {
            Files.writeString(file, text, StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public void setText(String text) {
        this.text = text;
    }

    /** Allows the JList to sort by note names. Not by the weird names it gives for objects.
     *
     * @return Note Name
     */
    @Override
    public String toString() {
        return this.name;
    }
}
