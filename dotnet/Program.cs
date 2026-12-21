using Library.Endpoints;
using Library.Services;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddSingleton<IBookStore, InMemoryBookStore>();
builder.Services.AddSingleton<IMemberStore, InMemoryMemberStore>();
builder.Services.AddSingleton<ILoanStore, InMemoryLoanStore>();
builder.Services.AddSingleton(TimeProvider.System);
builder.Services.AddScoped<LoanService>();

builder.Services.AddValidation();
builder.Services.AddProblemDetails(options => options.CustomizeProblemDetails = ValidationProblem.UseContractShape);
builder.Services.AddExceptionHandler<LoanConflictHandler>();
builder.Services.AddExceptionHandler<NotFoundHandler>();
builder.Services.AddExceptionHandler<BadRequestHandler>();
builder.Services.Configure<RouteHandlerOptions>(options => options.ThrowOnBadRequest = true);
builder.Services.AddOpenApi();

var app = builder.Build();

app.Use(async (context, next) =>
{
    var id = context.Request.Headers["X-Correlation-Id"].FirstOrDefault() ?? Guid.NewGuid().ToString();
    context.Items["CorrelationId"] = id;
    context.Response.OnStarting(() =>
    {
        context.Response.Headers["X-Correlation-Id"] = id;
        return Task.CompletedTask;
    });
    app.Logger.LogInformation("{Method} {Path} correlation {CorrelationId}",
        context.Request.Method, context.Request.Path, id);
    await next(context);
});

app.UseExceptionHandler();
app.UseStatusCodePages();

if (app.Environment.IsDevelopment()) app.MapOpenApi();

app.MapBooks();
app.MapMembers();
app.MapLoans();

app.Run();

public partial class Program { }
