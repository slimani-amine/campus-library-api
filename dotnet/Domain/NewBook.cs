using System.ComponentModel.DataAnnotations;

namespace Library.Domain;

public record NewBook(
    [property: Required, StringLength(200)] string Title,
    [property: Required] string Author,
    [property: RegularExpression(@"^\d{13}$")] string? Isbn);
