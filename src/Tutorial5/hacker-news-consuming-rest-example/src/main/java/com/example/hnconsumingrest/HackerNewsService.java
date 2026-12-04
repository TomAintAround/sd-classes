package com.example.hnconsumingrest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

@Service
public class HackerNewsService {
	private final HackerNewsRepository repository;

	public HackerNewsService(HackerNewsRepository repository) {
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
