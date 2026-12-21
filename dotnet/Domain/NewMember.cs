using System.ComponentModel.DataAnnotations;

namespace Library.Domain;

public record NewMember(
    [property: Required] string Name,
    [property: Required, EmailAddress] string Email);
