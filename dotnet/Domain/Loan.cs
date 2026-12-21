namespace Library.Domain;

public record Loan(long Id, long BookId, long MemberId, DateTime LoanedAt, DateTime? ReturnedAt)
{
    public bool IsActive() => ReturnedAt is null;
}
