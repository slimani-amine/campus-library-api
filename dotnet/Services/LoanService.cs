using Library.Domain;

namespace Library.Services;

public class LoanService(IBookStore books, IMemberStore members, ILoanStore loans, TimeProvider clock)
{
    private const int MaxActiveLoans = 3;

    public Loan Borrow(long bookId, long memberId)
    {
        var book = books.Find(bookId) ?? throw new NotFoundException($"Book {bookId} does not exist");
        if (members.Find(memberId) is null)
            throw new NotFoundException($"Member {memberId} does not exist");

        if (!book.Available)
            throw new LoanConflictException($"Book {bookId} is already on loan");

        var active = loans.All().Count(l => l.MemberId == memberId && l.IsActive());
        if (active >= MaxActiveLoans)
            throw new LoanConflictException($"Member {memberId} already has {MaxActiveLoans} active loans");

        // Same race as in Lab 2: two requests can both pass the checks before one of them saves.
        books.Save(book with { Available = false });
        return loans.Add(bookId, memberId, clock.GetUtcNow().UtcDateTime);
    }

    public Loan GiveBack(long loanId)
    {
        var loan = loans.Find(loanId) ?? throw new NotFoundException($"Loan {loanId} does not exist");
        if (!loan.IsActive())
            throw new LoanConflictException($"Loan {loanId} was already returned");

        var returned = loans.Save(loan with { ReturnedAt = clock.GetUtcNow().UtcDateTime });
        if (books.Find(loan.BookId) is { } book)
            books.Save(book with { Available = true });
        return returned;
    }
}
