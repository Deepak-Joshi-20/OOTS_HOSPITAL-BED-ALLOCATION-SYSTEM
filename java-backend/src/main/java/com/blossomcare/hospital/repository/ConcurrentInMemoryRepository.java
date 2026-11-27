package com.blossomcare.hospital.repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Thread-safe generic repository backed by an order-preserving {@link LinkedHashMap}
 * guarded by a {@link ReentrantReadWriteLock} for high-concurrency read/write isolation.
 *
 * @param <T>  domain entity type
 * @param <ID> identifier type
 */
public class ConcurrentInMemoryRepository<T, ID> implements InMemoryCrudRepository<T, ID> {

    private final Map<ID, T> store = new LinkedHashMap<>();
    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();

    @Override
    public T save(ID id, T entity) {
        if (id == null || entity == null) {
            throw new IllegalArgumentException("Entity ID and instance cannot be null.");
        }
        rwLock.writeLock().lock();
        try {
            store.put(id, entity);
            return entity;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    @Override
    public Optional<T> findById(ID id) {
        if (id == null) {
            return Optional.empty();
        }
        rwLock.readLock().lock();
        try {
            return Optional.ofNullable(store.get(id));
        } finally {
            rwLock.readLock().unlock();
        }
    }

    @Override
    public List<T> findAll() {
        rwLock.readLock().lock();
        try {
            return Collections.unmodifiableList(new ArrayList<>(store.values()));
        } finally {
            rwLock.readLock().unlock();
        }
    }

    @Override
    public List<T> findByFilter(Predicate<T> predicate) {
        if (predicate == null) {
            return findAll();
        }
        rwLock.readLock().lock();
        try {
            return store.values().stream()
                    .filter(predicate)
                    .collect(Collectors.toUnmodifiableList());
        } finally {
            rwLock.readLock().unlock();
        }
    }

    @Override
    public boolean existsById(ID id) {
        if (id == null) {
            return false;
        }
        rwLock.readLock().lock();
        try {
            return store.containsKey(id);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    @Override
    public void deleteById(ID id) {
        if (id == null) {
            return;
        }
        rwLock.writeLock().lock();
        try {
            store.remove(id);
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    @Override
    public long count() {
        rwLock.readLock().lock();
        try {
            return store.size();
        } finally {
            rwLock.readLock().unlock();
        }
    }
}
