package com.example.hnconsumingrest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class HackerNewsController {
	private static final Logger logger = LoggerFactory.getLogger(HackerNewsController.class);

	private final HackerNewsService service;

	public HackerNewsController(HackerNewsService service) {
		this.service = service;
	}

	@GetMapping(value = "/hackernewstopstories", produces = { MediaType.APPLICATION_JSON_VALUE })
	public List<HackerNewsItemRecord> hackerNewsTopStories(@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "50") int limit) {
		long start = System.currentTimeMillis();

		List<HackerNewsItemRecord> stories;
		try {
			stories = service.searchTopStories(search, limit);
		} catch (RestClientException e) {
			logger.error("Hacker News API request failed", e);
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to retrieve data from Hacker News");
		}

		logger.info(
				"GET /hackernewstopstories -> Retrieved {} matching stories in {} ms",
				stories.size(),
				System.currentTimeMillis() - start);
		return stories;
	}
}
