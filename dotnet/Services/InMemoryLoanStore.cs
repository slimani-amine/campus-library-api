using System.Collections.Concurrent;
using Library.Domain;

namespace Library.Services;

public class InMemoryLoanStore : ILoanStore
{
    private readonly ConcurrentDictionary<long, Loan> _loans = new();
    private long _lastId;

    public IReadOnlyList<Loan> All() => _loans.Values.OrderBy(l => l.Id).ToList();

    public Loan? Find(long id) => _loans.GetValueOrDefault(id);

    public Loan Add(long bookId, long memberId, DateTime loanedAt)
    {
        var id = Interlocked.Increment(ref _lastId);
        return Save(new Loan(id, bookId, memberId, loanedAt, null));
    }

    public Loan Save(Loan loan)
    {
        _loans[loan.Id] = loan;
        return loan;
    }
}
