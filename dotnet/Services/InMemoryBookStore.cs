using System.Collections.Concurrent;
using Library.Domain;

namespace Library.Services;

public class InMemoryBookStore : IBookStore
{
    private readonly ConcurrentDictionary<long, Book> _books = new();
    private long _lastId;

    public IReadOnlyList<Book> All() => _books.Values.OrderBy(b => b.Id).ToList();

    public Book? Find(long id) => _books.GetValueOrDefault(id);

    public Book Add(NewBook request)
    {
        var id = Interlocked.Increment(ref _lastId);
        return Save(new Book(id, request.Title, request.Author, request.Isbn, true));
    }

    public Book Save(Book book)
    {
        _books[book.Id] = book;
        return book;
    }

    public bool Remove(long id) => _books.TryRemove(id, out _);
}
