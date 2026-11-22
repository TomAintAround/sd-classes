package search;

import java.net.URI;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

public class IndexServer extends UnicastRemoteObject implements Index {
    private static final int port = 8183;
    private static final String bindingName = "index";

    private final Object queueLock = new Object(); // blank object to reference when synchronizing
    private final ArrayDeque<String> urlsToIndex = new ArrayDeque<>();
    private final Set<String> queuedOrClaimed = new HashSet<>();
    private final Set<String> processed = new HashSet<>(); // For statistics. Since there can be
                                                           // repeated URLs, we must track them
    private final ConcurrentMap<String, Set<String>> indexed = new ConcurrentHashMap<>();

    // For statistics
    private final AtomicLong pagesClaimed = new AtomicLong();
    private final AtomicLong wordsRecorded = new AtomicLong();
    private final long startedAt = System.currentTimeMillis();

    public IndexServer() throws RemoteException {
        super();
        putNew("https://pt.wikipedia.org/wiki/Wikip%C3%A9dia:P%C3%A1gina_principal");
    }

    public static void main(String args[]) {
        try {
            IndexServer server = new IndexServer();
            Registry registry;
            try {
                registry = LocateRegistry.createRegistry(port);
            } catch (RemoteException alreadyExists) {
                registry = LocateRegistry.getRegistry(port);
                registry.list(); // Verify that an existing registry is reachable.
            }
            registry.rebind(bindingName, server);
            System.out.println("Index server ready on port " + port + ".");
            System.out.println("Commands: enter a URL to queue it, a word to search,");
            System.out.println("'stats' for statistics, or 'quit' to exit.");

            try (Scanner scanner = new Scanner(System.in)) {
                while (true) {
                    System.out.print("> ");
                    if (!scanner.hasNextLine()) {
                        break;
                    }
                    String input = scanner.nextLine().trim();
                    if (input.isEmpty()) {
                        continue;
                    }
                    if (input.equalsIgnoreCase("quit") || input.equalsIgnoreCase("exit")) {
                        break;
                    }
                    if (input.equalsIgnoreCase("stats")) {
                        server.printStats();
                    } else if (input.startsWith("http://") || input.startsWith("https://")) {
                        server.putNew(input);
                    } else {
                        List<String> results = server.searchWord(input);
                        if (results.isEmpty()) {
                            System.out.println("No indexed URLs found for: " + input);
                        } else {
                            System.out.println("URLs containing \"" + input + "\":");
                            results.forEach(System.out::println);
                        }
                    }
                }
            } finally {
                registry.unbind(bindingName);
                UnicastRemoteObject.unexportObject(server, true);
            }
        } catch (Exception e) {
            System.err.println("Index server failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public String takeNext() throws RemoteException {
        synchronized (queueLock) {
            String url = urlsToIndex.pollFirst();
            if (url == null) {
                return null;
            }
            pagesClaimed.incrementAndGet();
            System.out.println("Worker claimed: " + url);
            return url;
        }
    }

    @Override
    public void putNew(String url) throws RemoteException {
        if (url == null || url.isBlank())
            return;
        String normalizedUrl = normalizeUrl(url);
        if (normalizedUrl == null) {
            System.out.println("Ignored invalid URL: " + url);
            return;
        }
        synchronized (queueLock) {
            // If failed, link already exists
            if (queuedOrClaimed.add(normalizedUrl)) {
                urlsToIndex.addLast(normalizedUrl);
                System.out.println("Queued URL: " + normalizedUrl);
            }
        }
    }

    @Override
    public void addToIndex(String word, String url) throws RemoteException {
        if (word == null || url == null || word.isBlank() || url.isBlank()) {
            return;
        }
        String normalizedWord = word.toLowerCase(Locale.ROOT).trim();
        String normalizedUrl = normalizeUrl(url);
        if (normalizedUrl == null) {
            return;
        }
        indexed.computeIfAbsent(normalizedWord, w -> ConcurrentHashMap.newKeySet())
                .add(normalizedUrl);
        wordsRecorded.incrementAndGet();
    }

    @Override
    public List<String> searchWord(String word) throws RemoteException {
        if (word == null || word.isBlank()) {
            return List.of();
        }
        Set<String> urls = indexed.get(word.toLowerCase(Locale.ROOT).trim());
        if (urls == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>(urls);
        result.sort(String::compareTo);
        return result;
    }

    // Robots call this
    @Override
    public void markProcessed(String url) throws RemoteException {
        String normalizedUrl = normalizeUrl(url);
        if (normalizedUrl != null) {
            synchronized (queueLock) {
                processed.add(normalizedUrl);
            }
        }
    }

    private static String normalizeUrl(String url) {
        try {
            URI uri = URI.create(url.trim()).normalize();
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                    || uri.getHost() == null) {
                return null;
            }

            URI clean = new URI(scheme.toLowerCase(Locale.ROOT), uri.getUserInfo(),
                    uri.getHost().toLowerCase(Locale.ROOT), uri.getPort(),
                    uri.getPath(), uri.getQuery(), null);
            return clean.toASCIIString();
        } catch (Exception e) {
            return null;
        }
    }

    private void printStats() {
        long elapsedSeconds = Math.max(1, (System.currentTimeMillis() - startedAt) / 1000);
        int queued;
        int done;
        synchronized (queueLock) {
            queued = urlsToIndex.size();
            done = processed.size();
        }
        Runtime runtime = Runtime.getRuntime();
        long usedBytes = runtime.totalMemory() - runtime.freeMemory();
        System.out.printf(
                "Pages claimed: %d | pages completed: %d | queued: %d | words recorded: %d | uptime: %ds | used memory: %.1f MiB%n",
                pagesClaimed.get(), done, queued, wordsRecorded.get(), elapsedSeconds, usedBytes / (1024.0 * 1024.0));
    }
}
