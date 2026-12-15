package com.example.assignment.repository;

import com.example.assignment.exception.UserStoreCapacityExceededException;
import com.example.assignment.model.User;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryUserRepository {

    public static final int DEFAULT_MAX_CAPACITY = 10_000;

    private final ConcurrentHashMap<Long, User> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(0);
    private final Object capacityLock = new Object();
    private final int maxCapacity;

    public InMemoryUserRepository() {
        this(DEFAULT_MAX_CAPACITY);
    }

    @Autowired
    public InMemoryUserRepository(@Value("${app.user-store.max-capacity:10000}") int maxCapacity) {
        if (maxCapacity <= 0) {
            throw new IllegalArgumentException("app.user-store.max-capacity must be positive");
        }
        this.maxCapacity = maxCapacity;
    }

    public List<User> findAll() {
        return store.values().stream()
                .sorted(Comparator.comparing(User::getId))
                .map(this::copyOf)
                .toList();
    }

    public Optional<User> findById(Long id) {
        return Optional.ofNullable(store.get(id))
                .map(this::copyOf);
    }

    public User save(User user) {
        if (ObjectUtils.isEmpty(user)) {
            throw new IllegalArgumentException("User must not be null");
        }
        synchronized (capacityLock) {
            Long requestedId = user.getId();
            boolean isExisting = ObjectUtils.isNotEmpty(requestedId) && store.containsKey(requestedId);
            if (!isExisting && store.size() >= maxCapacity) {
                throw new UserStoreCapacityExceededException(maxCapacity);
            }

            long id;
            if (ObjectUtils.isNotEmpty(requestedId)) {
                id = requestedId;
                idGenerator.updateAndGet(curr -> Math.max(curr, id));
            } else {
                id = idGenerator.incrementAndGet();
            }

            User storedUser = copyWithId(id, user);
            store.put(id, storedUser);
            return copyOf(storedUser);
        }
    }

    public void saveAll(List<User> users) {
        if (ObjectUtils.isEmpty(users)) {
            return;
        }
        for (User user : users) {
            if (ObjectUtils.isEmpty(user)) {
                continue;
            }
            if (ObjectUtils.isNotEmpty(user.getId())) {
                idGenerator.updateAndGet(curr -> Math.max(curr, user.getId()));
            }
            save(user);
        }
    }

    public Optional<User> update(Long id, User updatedUser) {
        User result = store.computeIfPresent(id, (key, existing) -> copyWithId(key, updatedUser));
        return Optional.ofNullable(result).map(this::copyOf);
    }

    public boolean deleteById(Long id) {
        return ObjectUtils.isNotEmpty(store.remove(id));
    }

    private User copyOf(User source) {
        return copyWithId(source.getId(), source);
    }

    private User copyWithId(Long id, User source) {
        return User.builder()
                .id(id)
                .name(source.getName())
                .username(source.getUsername())
                .email(source.getEmail())
                .phone(source.getPhone())
                .website(source.getWebsite())
                .build();
    }
}
