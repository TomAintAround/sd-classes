package com.example.servingwebcontent.beans;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class SessionStore implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final String USERS = "users";
    private static final String CURRENT_USER = "currentUser";
    private final Map<String, Object> attributes = Collections.synchronizedMap(new LinkedHashMap<>());

    public SessionStore() {
        set(USERS, new HashSet<String>());
    }

    public void set(String key, Object value) {
        if (value == null) {
            attributes.remove(key);
        } else {
            attributes.put(key, value);
        }
    }

    public Object get(String key) {
        return attributes.get(key);
    }

    public <T> T get(String key, Class<T> type) {
        Object value = attributes.get(key);
        return type.isInstance(value) ? type.cast(value) : null;
    }

    public <T> T getOrDefault(String key, Class<T> type, T defaultValue) {
        T value = get(key, type);
        return value != null ? value : defaultValue;
    }

    public boolean has(String key) {
        return attributes.containsKey(key);
    }

    public Object remove(String key) {
        if (key == USERS || key == CURRENT_USER)
            return null;

        return attributes.remove(key);
    }

    public void clear() {
        attributes.clear();
        set(USERS, new HashSet<String>());
    }

    public Map<String, Object> asMap() {
        synchronized (attributes) {
            return new LinkedHashMap<>(attributes);
        }
    }

    public int next(String key) {
        synchronized (attributes) {
            int n = getOrDefault(key, Integer.class, 0) + 1;
            attributes.put(key, n);
            return n;
        }
    }

    public String getCurrentUser() {
        return get(CURRENT_USER, String.class);
    }

    public boolean isLoggedIn() {
        return getCurrentUser() != null;
    }

    public boolean userExists(String username) {
        @SuppressWarnings("unchecked")
        Set<String> users = get(USERS, Set.class);
        if (users == null)
            return false;

        return users.contains(username);
    }

    public void logIn(String username) {
        if (!userExists(username))
            registerUser(username);

        set(CURRENT_USER, username);
    }

    public void logOut() {
        set(CURRENT_USER, null);
    }

    public void registerUser(String username) {
        synchronized (attributes) {
            @SuppressWarnings("unchecked")
            Set<String> users = getOrDefault(USERS, Set.class, new HashSet<>());
            users.add(username);
            attributes.put(USERS, users);
        }
    }

    public void removeUser(String username) {
        synchronized (attributes) {
            @SuppressWarnings("unchecked")
            Set<String> users = getOrDefault(USERS, Set.class, new HashSet<>());
            users.remove(username);
            attributes.put(USERS, users);
        }
        logOut();
    }
}
