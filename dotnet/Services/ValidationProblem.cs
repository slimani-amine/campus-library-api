using System.Text.Json;
using Microsoft.AspNetCore.Mvc;

namespace Library.Services;

public record FieldError(string Field, string Message);

public static class ValidationProblem
{
    public static ProblemDetails With(params FieldError[] errors) => new()
    {
        Type = "https://tools.ietf.org/html/rfc9110#section-15.5.1",
        Title = "Bad Request",
        Status = StatusCodes.Status400BadRequest,
        Detail = "Validation failed",
        Extensions = { ["errors"] = errors }
    };

    // AddValidation() answers with "errors": { "Title": ["..."] } but the contract wants
    // "errors": [ { "field": "title", "message": "..." } ], so the shape is changed here.
    public static void UseContractShape(ProblemDetailsContext context)
    {
        if (context.ProblemDetails is not HttpValidationProblemDetails validation) return;

        var errors = validation.Errors
            .SelectMany(e => e.Value.Select(message => new FieldError(JsonNamingPolicy.CamelCase.ConvertName(e.Key), message)))
            .OrderBy(e => e.Field)
            .ToArray();

        context.ProblemDetails = With(errors);
    }
}
