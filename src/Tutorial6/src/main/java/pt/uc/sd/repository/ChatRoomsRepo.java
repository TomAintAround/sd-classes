package pt.uc.sd.repository;

import java.util.Collections;
import java.util.Set;

import org.springframework.stereotype.Repository;

@Repository
public class ChatRoomsRepo {
	private final Set<String> rooms = Collections.synchronizedSet(Set.of("room1", "room2", "room3"));

	public boolean exists(String room) {
		return rooms.contains(room);
	}
}
