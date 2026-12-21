using Library.Domain;
using Library.Services;

namespace Library.Endpoints;

public static class BookEndpoints
{
    public static IEndpointRouteBuilder MapBooks(this IEndpointRouteBuilder app)
    {
        var g = app.MapGroup("/api/books");

        g.MapGet("/", (IBookStore s) => s.All());

        g.MapGet("/{id:long}", (long id, IBookStore s) =>
            s.Find(id) is { } b ? TypedResults.Ok(b) : Results.NotFound());

        g.MapPost("/", (NewBook req, IBookStore s) =>
        {
            var created = s.Add(req);
            return TypedResults.Created($"/api/books/{created.Id}", created);
        });

        g.MapPut("/{id:long}", (long id, NewBook req, IBookStore s) =>
        {
            if (s.Find(id) is not { } current) return Results.NotFound();
            var updated = s.Save(current with { Title = req.Title, Author = req.Author, Isbn = req.Isbn });
            return TypedResults.Ok(updated);
        });

        g.MapDelete("/{id:long}", (long id, IBookStore s) =>
            s.Remove(id) ? Results.NoContent() : Results.NotFound());

        return app;
    }
}
