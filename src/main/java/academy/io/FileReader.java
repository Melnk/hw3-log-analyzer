package academy.io;

import java.nio.file.Path;
import java.util.stream.Stream;

public interface FileReader {
    Stream<String> read(Path path);
}
