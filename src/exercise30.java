import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

public class exercise30 {

    private static BlockingQueue<String> wordQueue = new LinkedBlockingQueue<>();
    private static BlockingQueue<Map<String, Integer>> freqQueue = new LinkedBlockingQueue<>();
    private static Set<String> stopWords = new HashSet<>();

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("Usage: java exercise30 <input_file>");
            return;
        }

        String inputFile = args[0];
        Path stopWordsPath = Paths.get("../stop_words.txt");

        stopWords.addAll(Arrays.asList(Files.readString(stopWordsPath).split(",")));

        String content = Files.readString(Paths.get(inputFile)).toLowerCase();
        Matcher matcher = Pattern.compile("[a-z]{2,}").matcher(content);
        while (matcher.find()) {
            wordQueue.put(matcher.group());
        }

        int numWorkers = 5;
        ExecutorService executor = Executors.newFixedThreadPool(numWorkers);
        for (int i = 0; i < numWorkers; i++) {
            executor.execute(() -> processWords());
        }

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.MINUTES);

        Map<String, Integer> wordFreqs = new HashMap<>();
        freqQueue.forEach(freqMap -> {
            for (var entry : freqMap.entrySet()) {
                wordFreqs.merge(entry.getKey(), entry.getValue(), Integer::sum);
            }
        });

        wordFreqs.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
                .limit(25)
                .forEach(e -> System.out.println(e.getKey() + " - " + e.getValue()));
    }

    private static void processWords() {
        Map<String, Integer> localFreqs = new HashMap<>();
        while (true) {
            String word = wordQueue.poll();
            if (word == null)
                break;
            if (!stopWords.contains(word)) {
                localFreqs.merge(word, 1, Integer::sum);
            }
        }
        freqQueue.add(localFreqs);
    }
}

