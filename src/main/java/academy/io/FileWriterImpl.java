package academy.io;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class FileWriterImpl {

    public void write(String path, String content) throws Exception {
        var p = Path.of(path);

        Path parent = p.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Files.writeString(p, content, StandardOpenOption.CREATE_NEW);
    }
}
