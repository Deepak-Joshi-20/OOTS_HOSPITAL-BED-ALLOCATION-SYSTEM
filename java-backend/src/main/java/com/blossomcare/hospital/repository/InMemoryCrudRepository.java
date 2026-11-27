package com.blossomcare.hospital.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Generic CRUD repository contract demonstrating Java <b>Generics</b> ({@code <T, ID>})
 * and functional {@link Predicate} querying across Blossom Care domain entities.
 *
 * @param <T>  domain entity type
 * @param <ID> entity primary identifier type
 */
public interface InMemoryCrudRepository<T, ID> {

    T save(ID id, T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    List<T> findByFilter(Predicate<T> predicate);

    boolean existsById(ID id);

    void deleteById(ID id);

    long count();
}
