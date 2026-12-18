package com.sucms.interfaces;

import com.sucms.exceptions.InvalidIdException;
import java.util.List;

/**
 * Search operations shared by every service that manages a collection of
 * entities (users, books, courses, events).
 *
 * @param <T> type of entity being searched
 */
public interface Searchable<T> {

    /**
     * Finds an entity by its unique ID.
     *
     * @throws InvalidIdException if no entity has that ID
     */
    T findById(String id) throws InvalidIdException;

    /**
     * Returns all entities whose ID / name / title / author etc. contains the
     * keyword (case-insensitive). A blank keyword returns everything.
     */
    List<T> search(String keyword);
}
