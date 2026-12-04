package pt.uc.sd.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import pt.uc.sd.client.HackerNewsClient;
import pt.uc.sd.model.HackerNewsItemRecord;

@Service
public class HackerNewsService {

	private final HackerNewsClient repository;

	public HackerNewsService(HackerNewsClient repository) {
		this.repository = repository;
	}

	public List<Integer> getTopStoryIds() throws RestClientException {
		return repository.getTopStoryIds();
	}

	public List<HackerNewsItemRecord> searchTopStories(String search, int numStories) throws RestClientException {
		if (numStories <= 0) {
			throw new IllegalArgumentException(
					"Number of stories must be positive");
		}

		List<Integer> ids = new ArrayList<>();
		ids = getTopStoryIds();

		String normalizedSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
		List<HackerNewsItemRecord> stories = ids
				.parallelStream()
				.map(repository::getStoryItem)
				.filter(story -> normalizedSearch.isBlank()
						|| (story.title() != null && story.title().toLowerCase(Locale.ROOT).contains(normalizedSearch)))
				.limit(numStories)
				.toList();

		return stories;
	}
}
