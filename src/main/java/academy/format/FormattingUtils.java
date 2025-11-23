package academy.format;

import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

public class FormattingUtils {

    private FormattingUtils() {
        // utility class
    }

    public static <K> java.util.List<Map.Entry<K, Long>> sortByValueDesc(Map<K, Long> map) {
        return map.entrySet().stream()
                .sorted(Map.Entry.<K, Long>comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toList());
    }
}
