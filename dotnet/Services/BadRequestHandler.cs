using Microsoft.AspNetCore.Diagnostics;
using Microsoft.AspNetCore.Mvc;

namespace Library.Services;

public class BadRequestHandler(IProblemDetailsService problems) : IExceptionHandler
{
    public async ValueTask<bool> TryHandleAsync(HttpContext context, Exception exception, CancellationToken ct)
    {
        if (exception is not BadHttpRequestException) return false;

        var noBody = context.Request.ContentLength is null or 0;
        var problem = noBody
            ? ValidationProblem.With(new FieldError("body", "must not be null"))
            : new ProblemDetails { Status = StatusCodes.Status400BadRequest, Detail = "Request body is not valid JSON" };

        context.Response.StatusCode = StatusCodes.Status400BadRequest;
        return await problems.TryWriteAsync(new ProblemDetailsContext
        {
            HttpContext = context,
            Exception = exception,
            ProblemDetails = problem
        });
    }
}
