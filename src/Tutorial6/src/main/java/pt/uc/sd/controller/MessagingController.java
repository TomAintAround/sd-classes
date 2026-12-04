package pt.uc.sd.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.HtmlUtils;

import pt.uc.sd.model.HackerNewsItemRecord;
import pt.uc.sd.model.Message;
import pt.uc.sd.repository.ChatRoomsRepo;
import pt.uc.sd.service.HackerNewsService;

import org.springframework.stereotype.Controller;

@Controller
public class MessagingController {
	private static final Logger logger = LoggerFactory.getLogger(MessagingController.class);

	private final ChatRoomsRepo rooms;
	private final HackerNewsService hackerNews;

	public MessagingController(ChatRoomsRepo rooms, HackerNewsService hackerNews) {
		this.rooms = rooms;
		this.hackerNews = hackerNews;
	}

	@MessageMapping("/message/{room}")
	@SendTo("/topic/messages/{room}")
	public Message onMessage(@DestinationVariable String room, Message message) {
		if (!rooms.exists(room)) {
			throw new IllegalArgumentException("Unknown room: " + room);
		}

		System.out.println("Message received " + message);
		try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}

		String[] contentSplit = message.content().trim().split(" ");
		if (contentSplit[0].equals("/hnewstop")) {
			String search = contentSplit.length > 1 ? contentSplit[1] : "";
			int limit = contentSplit.length > 2 ? Integer.parseInt(contentSplit[2]) : 10;

			List<HackerNewsItemRecord> news;
			try {
				news = hackerNews.searchTopStories(search, limit);
			} catch (RestClientException e) {
				logger.error("Hacker News API request failed", e);
				return new Message(
						HtmlUtils.htmlEscape("HackerNewsBot"),
						HtmlUtils.htmlEscape("Unable to retrieve data from Hacker News"));
			}

			List<String> lines = news
					.parallelStream()
					.map(article -> "<br>" + article.by() + ": <a href=\"" + HtmlUtils.htmlEscape(article.url()) + "\">"
							+ HtmlUtils.htmlEscape(article.title()) + "</a>")
					.toList();

			if (lines.isEmpty())
				return null;

			return new Message(
					HtmlUtils.htmlEscape("HackerNewsBot"),
					String.join("", lines));
		} else {
			return new Message(
					HtmlUtils.htmlEscape(message.username()),
					HtmlUtils.htmlEscape(message.content()));
		}
	}
}
