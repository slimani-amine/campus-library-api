namespace Library.Domain;

public record Book(long Id, string Title, string Author, string? Isbn, bool Available);
