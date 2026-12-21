using System.ComponentModel.DataAnnotations;

namespace Library.Domain;

public record NewLoan(
    [property: Required] long? BookId,
    [property: Required] long? MemberId);
