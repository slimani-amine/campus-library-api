package edu.campus.library.service;

import edu.campus.library.domain.Book;
import edu.campus.library.domain.NewBook;
import edu.campus.library.repository.Books;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

// Request-scoped: the generated Jakarta Data repositories (Books_, Members_, Loans_) are @Dependent
// and each holds one Hibernate StatelessSession, which is not thread-safe. A request-scoped service
// gets its own repository instances, so a session is never shared by two requests at once.
@RequestScoped
@Logged
@Transactional
public class BookService {

    private Books books;

    protected BookService() {
    }

    @Inject
    public BookService(Books books) {
        this.books = books;
    }

    public List<Book> findAll() {
        return books.findAll();
    }

    public Book find(long id) {
        return books.findById(id).orElseThrow(() -> new NotFoundException("Book " + id + " does not exist"));
    }

    public Book create(NewBook newBook) {
        return books.insert(new Book(newBook.title(), newBook.author(), newBook.isbn(), true));
    }

    public Book update(long id, NewBook changes) {
        Book book = find(id);
        book.setTitle(changes.title());
        book.setAuthor(changes.author());
        book.setIsbn(changes.isbn());
        return books.update(book);
    }

    public void delete(long id) {
        if (books.deleteById(id) == 0) {
            throw new NotFoundException("Book " + id + " does not exist");
        }
    }
}
