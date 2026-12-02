package edu.campus.library.repository;

import edu.campus.library.domain.Book;
import jakarta.data.repository.Delete;
import jakarta.data.repository.Find;
import jakarta.data.repository.Insert;
import jakarta.data.repository.OrderBy;
import jakarta.data.repository.Repository;
import jakarta.data.repository.Update;

import java.util.List;
import java.util.Optional;

@Repository
public interface Books {

    @Find
    @OrderBy("id")
    List<Book> findAll();

    @Find
    Optional<Book> findById(long id);

    @Insert
    Book insert(Book book);

    // Checks @Version: throws OptimisticLockingFailureException when the row changed meanwhile.
    @Update
    Book update(Book book);

    @Delete
    long deleteById(long id);
}
