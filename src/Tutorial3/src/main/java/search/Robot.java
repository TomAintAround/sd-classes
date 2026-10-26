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
    private static final long maxTimeout = 64;

    public static void main(String[] args) {
        int port = 8183;
        String bindingName = "index";
        String host = args.length > 0 ? args[0] : "localhost";
        try {
            Index index = (Index) LocateRegistry.getRegistry(host, port).lookup(bindingName);

            long defaultTimeoutSeconds = 1;
            while (!Thread.currentThread().isInterrupted()) {
                String url = index.takeNext();
                if (url == null) {
                    // New URLs may arrive later through the server console.
                    TimeUnit.SECONDS.sleep(2);
                    continue;
                }

                processPage(index, url, defaultTimeoutSeconds);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            System.err.println("Robot stopped: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void processPage(Index index, String url, long timeout) {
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

            // Resolve relative links against the final page URL.
            for (Element link : doc.select("a[href]")) {
                String absoluteUrl = link.absUrl("href");
                if (absoluteUrl.startsWith("http://") || absoluteUrl.startsWith("https://")) {
                    index.putNew(absoluteUrl);
                }
            }
            index.markProcessed(finalUrl);
            System.out.println("Indexed page: " + finalUrl + " (" + doc.select("a[href]").size() + " links)");
        } catch (Exception e) {
            String message = e.getMessage();

            if (message != null && message.contains("Status=429")) {
                if (timeout > maxTimeout) {
                    System.err.println("Max retry timeout reached for " + url);
                    return;
                }

                try {
                    TimeUnit.SECONDS.sleep(timeout);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
                processPage(index, url, timeout * 2);
                return;
            }

            System.err.println("Could not process " + url + ": " + message);
        }
    }
}
