using Library.Domain;

namespace Library.Services;

public interface IBookStore
{
    IReadOnlyList<Book> All();
    Book? Find(long id);
    Book Add(NewBook request);
    Book Save(Book book);
    bool Remove(long id);
}
