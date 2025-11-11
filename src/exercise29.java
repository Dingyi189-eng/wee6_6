import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;

abstract class ActiveWFObject extends Thread {
    protected BlockingQueue<List<Object>> queue = new LinkedBlockingQueue<>();
    protected volatile boolean stopMe = false;

    public ActiveWFObject() {
        this.start();
    }

    public void send(List<Object> message) {
        queue.add(message);
    }

    @Override
    public void run() {
        try {
            while (!stopMe) {
                List<Object> message = queue.take();
                dispatch(message);
                if (message.get(0).equals("die")) {
                    stopMe = true;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    protected abstract void dispatch(List<Object> message);
}

class DataStorageManager extends ActiveWFObject {
    private String data = "";
    private StopWordManager stopWordManager;

    @Override
    protected void dispatch(List<Object> message) {
        switch ((String) message.get(0)) {
            case "init" -> init((String) message.get(1), (StopWordManager) message.get(2));
            case "send_word_freqs" -> processWords((ActiveWFObject) message.get(1));
            default -> stopWordManager.send(message);
        }
    }

    private void init(String pathToFile, StopWordManager stopWordManager) {
        this.stopWordManager = stopWordManager;
        try {
            data = new String(Files.readAllBytes(new File(pathToFile).toPath()));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        data = data.replaceAll("[\\W_]+", " ").toLowerCase();
    }

    private void processWords(ActiveWFObject recipient) {
        String[] words = data.split("\\s+");
        for (String w : words) {
            stopWordManager.send(List.of("filter", w));
        }
        stopWordManager.send(List.of("top25", recipient));
    }
}

class StopWordManager extends ActiveWFObject {
    private Set<String> stopWords = new HashSet<>();
    private WordFrequencyManager wordFreqsManager;

    @Override
    protected void dispatch(List<Object> message) {
        switch ((String) message.get(0)) {
            case "init" -> init((WordFrequencyManager) message.get(1));
            case "filter" -> filter((String) message.get(1));
            default -> wordFreqsManager.send(message);
        }
    }

    private void init(WordFrequencyManager manager) {
        this.wordFreqsManager = manager;
        try {
            String[] words = new String(Files.readAllBytes(new File("../stop_words.txt").toPath()))
                    .split(",");
            stopWords.addAll(Arrays.asList(words));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        for (char c = 'a'; c <= 'z'; c++) {
            stopWords.add(String.valueOf(c));
        }
    }

    private void filter(String word) {
        if (!stopWords.contains(word)) {
            wordFreqsManager.send(List.of("word", word));
        }
    }
}

class WordFrequencyManager extends ActiveWFObject {
    private Map<String, Integer> wordFreqs = new HashMap<>();

    @Override
    protected void dispatch(List<Object> message) {
        switch ((String) message.get(0)) {
            case "word" -> incrementCount((String) message.get(1));
            case "top25" -> top25((ActiveWFObject) message.get(1));
        }
    }

    private void incrementCount(String word) {
        wordFreqs.put(word, wordFreqs.getOrDefault(word, 0) + 1);
    }

    private void top25(ActiveWFObject recipient) {
        List<Map.Entry<String, Integer>> sorted =
                wordFreqs.entrySet().stream()
                        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                        .limit(25)
                        .toList();

        recipient.send(List.of("top25", sorted));
    }
}

class WordFrequencyController extends ActiveWFObject {
    private DataStorageManager storageManager;

    @Override
    protected void dispatch(List<Object> message) {
        switch ((String) message.get(0)) {
            case "run" -> runApp((DataStorageManager) message.get(1));
            case "top25" -> display((List<Map.Entry<String, Integer>>) message.get(1));
            default -> throw new RuntimeException("Message not understood: " + message.get(0));
        }
    }

    private void runApp(DataStorageManager storageManager) {
        this.storageManager = storageManager;
        storageManager.send(List.of("send_word_freqs", this));
    }

    private void display(List<Map.Entry<String, Integer>> freqs) {
        freqs.forEach(e -> System.out.println(e.getKey() + " - " + e.getValue()));
        storageManager.send(List.of("die"));
        stopMe = true;
    }
}

public class exercise29 {
    public static void main(String[] args) throws InterruptedException {
        if (args.length < 1) {
            System.out.println("Usage: java exercise29 <input_file>");
            return;
        }

        WordFrequencyManager wordFreqManager = new WordFrequencyManager();
        StopWordManager stopWordManager = new StopWordManager();
        stopWordManager.send(List.of("init", wordFreqManager));

        DataStorageManager storageManager = new DataStorageManager();
        storageManager.send(List.of("init", args[0], stopWordManager));

        WordFrequencyController wfController = new WordFrequencyController();
        wfController.send(List.of("run", storageManager));

        wordFreqManager.join();
        stopWordManager.join();
        storageManager.join();
        wfController.join();
    }
}



