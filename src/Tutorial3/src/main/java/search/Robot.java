package search;

import java.rmi.registry.LocateRegistry;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

public class Robot {
    private static final Set<String> stopWords = Set.of(
            "a", "an", "and", "are", "as", "at", "be", "been", "but", "by",
            "da", "das", "de", "do", "dos", "e", "em", "for", "from", "i",
            "in", "is", "it", "na", "nas", "no", "nos", "of", "on", "or",
            "os", "ou", "o", "the", "to", "um", "uma", "uns", "umas", "with",
            "sou", "és", "é", "somos", "sois", "são", "ser");
    private static final int maxRetries = 6;
    private static final int initialTimeoutSeconds = 1;
    private static final int maxTimeout = initialTimeoutSeconds * (int) Math.pow(2, maxRetries);

    public static void main(String[] args) {
        int port = 8183;
        String bindingName = "index";
        String host = args.length > 0 ? args[0] : "localhost";
        try {
            Index index = (Index) LocateRegistry.getRegistry(host, port).lookup(bindingName);

            while (!Thread.currentThread().isInterrupted()) {
                String url = index.takeNext();
                if (url == null) {
                    // New URLs may arrive later through the server console.
                    TimeUnit.SECONDS.sleep(2);
                    continue;
                }

                processPage(index, url);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            System.err.println("Robot stopped: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void processPage(Index index, String url) {
        int timeoutSeconds = initialTimeoutSeconds;

        for (int attempt = 0; attempt < maxRetries; attempt++) {
            try {
                Document doc = Jsoup.connect(url).get();
                String finalUrl = doc.location() == null || doc.location().isBlank()
                        ? url
                        : doc.location();

                String text = doc.body() == null ? doc.text() : doc.body().text();
                // Split every time no letter or number appear
                for (String token : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
                    if (token.length() < 2 || stopWords.contains(token)) {
                        continue;
                    }
                    index.addToIndex(token, finalUrl);
                }

                for (Element link : doc.select("a[href]")) {
                    String absoluteUrl = link.absUrl("href");
                    if (absoluteUrl.startsWith("http://") || absoluteUrl.startsWith("https://")) {
                        index.putNew(absoluteUrl);
                    }
                }
                index.markProcessed(finalUrl);
                System.out.println("Indexed page: " + finalUrl + " (" + doc.select("a[href]").size() + " links)");

                return;
            } catch (Exception e) {
                String message = e.getMessage();

                if (message == null || !message.contains("Status=429")) {
                    System.err.println("Could not process " + url + ": " + message);
                    return;
                }

                if (attempt == maxRetries) {
                    System.err.println("Max retries reached for " + url);
                    return;
                }

                try {
                    TimeUnit.SECONDS.sleep(timeoutSeconds);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }

                timeoutSeconds = Math.min(timeoutSeconds * 2, maxTimeout);
            }
        }
    }
}
