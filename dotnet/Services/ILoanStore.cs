using Library.Domain;

namespace Library.Services;

public interface ILoanStore
{
    IReadOnlyList<Loan> All();
    Loan? Find(long id);
    Loan Add(long bookId, long memberId, DateTime loanedAt);
    Loan Save(Loan loan);
}
