package academy.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class LogFileReader implements FileReader {

    public List<Path> expandPaths(List<String> paths) throws IOException {
        List<Path> result = new ArrayList<>();
        var fs = FileSystems.getDefault();

        for (String raw : paths) {
            if (raw.contains("*")) {
                PathMatcher matcher = fs.getPathMatcher("glob:" + raw);
                Path parent = Path.of(raw).getParent();
                if (parent == null) parent = Path.of(".");

                try (var stream = Files.walk(parent)) {
                    stream.filter(matcher::matches).forEach(result::add);
                }
            } else {
                result.add(Path.of(raw));
            }
        }
        return result;
    }

    @Override
    public Stream<String> read(Path path) {
        try {
            return Files.lines(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка чтения файла: " + path, e);
        }
    }
}
