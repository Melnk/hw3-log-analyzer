package academy.io;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class FileWriterImpl {

    public void write(String path, String content) throws Exception {
        var p = Path.of(path);

        Files.createDirectories(p.getParent());

        Files.writeString(
            p,
            content,
            StandardOpenOption.CREATE_NEW
        );
    }
}
