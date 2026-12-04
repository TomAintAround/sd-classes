import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class SinglePrompt {

	// Ollama endpoint
	static String serverAddress = "http://localhost:11434";

	public static void main(String[] args) {

		try {

			// Initiate the REST client.
			URL url = URI.create(serverAddress + "/api/generate").toURL();
			HttpURLConnection connection = (HttpURLConnection) url.openConnection();

			// HTTP Verb. Post requests data from the server.
			connection.setRequestMethod("POST");

			// We are interested in the output
			connection.setDoOutput(true);
			connection.setInstanceFollowRedirects(false);
			connection.setRequestProperty("Content-Type", "application/json");

			// Ask for the prompt
			String prompt;
			System.out.print("You:");

			// Read the prompt
			BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
			prompt = in.readLine();

			// Prepare the JSON payload
			String jsonInputString = String.format("{\"model\": \"gemma3:270m\", \"prompt\": \"%s\", \"stream\": false}",
					prompt.replace("\"", "\\\""));

			// Write the request
			OutputStream os = connection.getOutputStream();
			os.write(jsonInputString.getBytes());
			os.flush();
			os.close();

			System.out.print("Gemma3 (270m): ");

			// Read the response
			BufferedReader reader = new BufferedReader(
					new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
			String text;
			if ((text = reader.readLine()) != null) {
				text = text.replaceAll(".*\"response\"\\s*:\\s*\"(.*?)\".*", "$1");
				System.out.print(text.replace("\\n", "\n"));
			}

			reader.close();

			connection.disconnect();

		} catch (IOException e) {
			e.printStackTrace();
		}
	}
}
