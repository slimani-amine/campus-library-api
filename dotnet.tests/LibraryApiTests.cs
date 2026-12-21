using System.Net;
using System.Net.Http.Json;
using System.Text.Json;
using Microsoft.AspNetCore.Mvc.Testing;

namespace Library.Tests;

public class LibraryApiTests(WebApplicationFactory<Program> factory)
    : IClassFixture<WebApplicationFactory<Program>>
{
    private readonly HttpClient _client = factory.CreateClient();

    [Fact]
    public async Task Valid_book_returns_201_with_location()
    {
        var response = await _client.PostAsJsonAsync("/api/books",
            new { title = "Dune", author = "Frank Herbert", isbn = "9780441172719" });

        Assert.Equal(HttpStatusCode.Created, response.StatusCode);
        var id = await IdOf(response);
        Assert.EndsWith($"/api/books/{id}", response.Headers.Location!.ToString());
        Assert.Equal(HttpStatusCode.OK, (await _client.GetAsync(response.Headers.Location)).StatusCode);
    }

    [Fact]
    public async Task Blank_title_returns_400()
    {
        var response = await _client.PostAsJsonAsync("/api/books",
            new { title = "  ", author = "Someone", isbn = "9780441172719" });

        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
        var problem = await AssertProblem(response, 400);
        var fields = problem.GetProperty("errors").EnumerateArray().Select(e => e.GetProperty("field").GetString());
        Assert.Contains("title", fields);
    }

    [Fact]
    public async Task Unknown_book_id_returns_404()
    {
        var response = await _client.GetAsync("/api/books/999999999");

        Assert.Equal(HttpStatusCode.NotFound, response.StatusCode);
        await AssertProblem(response, 404);
    }

    [Fact]
    public async Task Delete_returns_204_then_book_is_gone()
    {
        var bookId = await CreateBook("To Delete");

        var response = await _client.DeleteAsync($"/api/books/{bookId}");

        Assert.Equal(HttpStatusCode.NoContent, response.StatusCode);
        Assert.Equal(HttpStatusCode.NotFound, (await _client.GetAsync($"/api/books/{bookId}")).StatusCode);
    }

    [Fact]
    public async Task Borrow_available_book_returns_201()
    {
        var bookId = await CreateBook("Borrow Me");
        var memberId = await CreateMember();

        var response = await Borrow(bookId, memberId);

        Assert.Equal(HttpStatusCode.Created, response.StatusCode);
        var loan = await response.Content.ReadFromJsonAsync<JsonElement>();
        Assert.Equal(bookId, loan.GetProperty("bookId").GetInt64());
        var book = await _client.GetFromJsonAsync<JsonElement>($"/api/books/{bookId}");
        Assert.False(book.GetProperty("available").GetBoolean());
    }

    [Fact]
    public async Task Borrow_same_book_twice_returns_409()
    {
        var bookId = await CreateBook("Popular Book");
        Assert.Equal(HttpStatusCode.Created, (await Borrow(bookId, await CreateMember())).StatusCode);

        var response = await Borrow(bookId, await CreateMember());

        Assert.Equal(HttpStatusCode.Conflict, response.StatusCode);
        await AssertProblem(response, 409);
    }

    [Fact]
    public async Task Fourth_loan_for_a_member_returns_409()
    {
        var memberId = await CreateMember();
        for (var i = 1; i <= 3; i++)
            Assert.Equal(HttpStatusCode.Created, (await Borrow(await CreateBook($"Book {i}"), memberId)).StatusCode);

        var response = await Borrow(await CreateBook("Book 4"), memberId);

        Assert.Equal(HttpStatusCode.Conflict, response.StatusCode);
        await AssertProblem(response, 409);
    }

    [Fact]
    public async Task Return_returns_200_and_book_is_available_again()
    {
        var bookId = await CreateBook("Return Me");
        var loanId = await IdOf(await Borrow(bookId, await CreateMember()));

        var response = await _client.PostAsync($"/api/loans/{loanId}/return", null);

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var loan = await response.Content.ReadFromJsonAsync<JsonElement>();
        Assert.Equal(JsonValueKind.String, loan.GetProperty("returnedAt").ValueKind);
        var book = await _client.GetFromJsonAsync<JsonElement>($"/api/books/{bookId}");
        Assert.True(book.GetProperty("available").GetBoolean());
    }

    private async Task<long> CreateBook(string title)
    {
        var response = await _client.PostAsJsonAsync("/api/books",
            new { title, author = "Test Author", isbn = "9780000000000" });
        Assert.Equal(HttpStatusCode.Created, response.StatusCode);
        return await IdOf(response);
    }

    private async Task<long> CreateMember()
    {
        var response = await _client.PostAsJsonAsync("/api/members",
            new { name = "Test Member", email = $"member{Guid.NewGuid():N}@campus.edu" });
        Assert.Equal(HttpStatusCode.Created, response.StatusCode);
        return await IdOf(response);
    }

    private Task<HttpResponseMessage> Borrow(long bookId, long memberId) =>
        _client.PostAsJsonAsync("/api/loans", new { bookId, memberId });

    private static async Task<long> IdOf(HttpResponseMessage response) =>
        (await response.Content.ReadFromJsonAsync<JsonElement>()).GetProperty("id").GetInt64();

    private static async Task<JsonElement> AssertProblem(HttpResponseMessage response, int status)
    {
        Assert.Equal("application/problem+json", response.Content.Headers.ContentType?.MediaType);
        var problem = await response.Content.ReadFromJsonAsync<JsonElement>();
        Assert.False(string.IsNullOrEmpty(problem.GetProperty("type").GetString()));
        Assert.False(string.IsNullOrEmpty(problem.GetProperty("title").GetString()));
        Assert.Equal(status, problem.GetProperty("status").GetInt32());
        return problem;
    }
}
