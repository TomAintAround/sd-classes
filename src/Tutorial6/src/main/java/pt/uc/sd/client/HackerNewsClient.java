package pt.uc.sd.client;

import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import pt.uc.sd.model.HackerNewsItemRecord;

@Repository
public class HackerNewsClient {
	private static final String serverAddress = "https://hacker-news.firebaseio.com/v0";

	private final RestTemplate restTemplate;

	public HackerNewsClient(RestTemplate restTemplate) {
		this.restTemplate = restTemplate;
	}

	public List<Integer> getTopStoryIds() throws RestClientException {
		return restTemplate.exchange(serverAddress + "/topstories.json", HttpMethod.GET, null,
				new ParameterizedTypeReference<List<Integer>>() {
				}).getBody();
	}

	@Cacheable(value = "stories", key = "#id")
	public HackerNewsItemRecord getStoryItem(Integer id) throws RestClientException {
		return restTemplate.getForObject(serverAddress + "/item/{id}.json", HackerNewsItemRecord.class, id);
	}
}
