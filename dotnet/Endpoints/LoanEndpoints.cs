using Library.Domain;
using Library.Services;

namespace Library.Endpoints;

public static class LoanEndpoints
{
    public static IEndpointRouteBuilder MapLoans(this IEndpointRouteBuilder app)
    {
        var g = app.MapGroup("/api/loans");

        g.MapPost("/", (NewLoan req, LoanService loans) =>
        {
            var loan = loans.Borrow(req.BookId!.Value, req.MemberId!.Value);
            return TypedResults.Created($"/api/loans/{loan.Id}", loan);
        });

        g.MapPost("/{id:long}/return", (long id, LoanService loans) => loans.GiveBack(id));

        return app;
    }
}
