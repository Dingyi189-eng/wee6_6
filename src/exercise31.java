import java.io.*;
import java.nio.file.*;
import java.util.*;


public class exercise31 {

    public static List<String> partition(String dataStr, int nLines) {
        List<String> partitions = new ArrayList<>();
        String[] lines = dataStr.split("\n");
        for (int i = 0; i < lines.length; i += nLines) {
            int end = Math.min(i + nLines, lines.length);
            partitions.add(String.join("\n", Arrays.copyOfRange(lines, i, end)));
        }
        return partitions;
    }

    public static List<Pair> splitWords(String dataStr) {
        List<Pair> result = new ArrayList<>();

        Set<String> stopWords = new HashSet<>();
        try {
            stopWords.addAll(Arrays.asList(Files.readString(Paths.get("../stop_words.txt")).split(",")));
        } catch (IOException e) {
            System.err.println("cannot read stop_words.txt");
        }

        for (char c = 'a'; c <= 'z'; c++) {
            stopWords.add(String.valueOf(c));
        }

        String cleaned = dataStr.replaceAll("[\\W_]+", " ").toLowerCase();
        String[] words = cleaned.split("\\s+");

        for (String w : words) {
            if (!stopWords.contains(w) && w.length() > 1) {
                result.add(new Pair(w, 1));
            }
        }
        return result;
    }

    public static List<Pair> countWords(List<Pair> list1, List<Pair> list2) {
        Map<String, Integer> map = new HashMap<>();

        for (List<Pair> lst : List.of(list1, list2)) {
            for (Pair p : lst) {
                map.merge(p.word, p.count, Integer::sum);
            }
        }

        return map.entrySet().stream()
                .map(e -> new Pair(e.getKey(), e.getValue()))
                .toList();
    }

    public static List<Pair> sort(List<Pair> wordFreq) {
        return wordFreq.stream()
                .sorted((a, b) -> Integer.compare(b.count, a.count))
                .toList();
    }

    public static String readFile(String path) throws IOException {
        return Files.readString(Paths.get(path));
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("usage: java exercise31 <input_file>");
            return;
        }

        String text = readFile(args[0]);
        List<String> partitions = partition(text, 200);

        List<List<Pair>> splits = partitions.stream()
                .map(exercise31::splitWords)
                .toList();

        List<Pair> reduced = splits.stream()
                .reduce(exercise31::countWords)
                .orElse(List.of());

        List<Pair> sorted = sort(reduced);
        sorted.stream().limit(25).forEach(p -> System.out.println(p.word + " - " + p.count));
    }

    static class Pair {
        String word;
        int count;
        Pair(String w, int c) {
            this.word = w;
            this.count = c;
        }
    }
}
