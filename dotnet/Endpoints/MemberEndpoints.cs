using Library.Domain;
using Library.Services;

namespace Library.Endpoints;

public static class MemberEndpoints
{
    public static IEndpointRouteBuilder MapMembers(this IEndpointRouteBuilder app)
    {
        var g = app.MapGroup("/api/members");

        g.MapGet("/", (IMemberStore s) => s.All());

        g.MapPost("/", (NewMember req, IMemberStore s) =>
        {
            var created = s.Add(req);
            return TypedResults.Created($"/api/members/{created.Id}", created);
        });

        return app;
    }
}
