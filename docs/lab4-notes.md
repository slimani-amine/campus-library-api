# Lab 4 notes

The same Campus Library API, rebuilt on ASP.NET Core 10. The code is in `dotnet/`, the xUnit
tests in `dotnet.tests/`.

## Opening questions

1. **What I expected to be shorter in .NET.** The start-up and the wiring. There is no WAR and no
   server to install, and one endpoint is one line of `MapGet`. It was true: the Jakarta `api`
   package has a class per resource plus five mappers, here I have three small endpoint files.
2. **How one test suite can check two implementations.** The tests only speak HTTP and take the
   base URL from `-Dapi.base`. They know nothing about the code behind it.
3. **What replaces `@ApplicationScoped`, `@Logged` and `ExceptionMapper`.** `AddSingleton`,
   a middleware (or an endpoint filter for one endpoint), and `IExceptionHandler` together with
   `AddProblemDetails()`.

## Part A notes

### Lifetimes

```csharp
builder.Services.AddSingleton<IBookStore, InMemoryBookStore>();
builder.Services.AddSingleton<IMemberStore, InMemoryMemberStore>();
builder.Services.AddSingleton<ILoanStore, InMemoryLoanStore>();
builder.Services.AddSingleton(TimeProvider.System);
builder.Services.AddScoped<LoanService>();
```

**Why a scoped store is forbidden.** The store is the data. With `AddScoped` every request would
get a new empty store, so a book created by a POST would be gone in the next GET.

**Why a singleton `LoanService` is only wasteful.** It has no state of its own, so it would still
work as a singleton. But it does its job inside one request, and keeping it scoped means that
later it can depend on something scoped (a `DbContext`) without becoming a captive dependency.
A singleton must never hold a scoped service.

### Correlation id

The middleware in `Program.cs` reads `X-Correlation-Id` from the request or creates a new one,
keeps it in `HttpContext.Items`, logs it, and sends it back in the response.

One thing I had to change from the chapter's version: I first wrote the header directly
(`context.Response.Headers[...] = id`) and it was missing on every 409 and 404 that came from an
exception. The exception handler clears the response headers before it writes the problem body.
With `context.Response.OnStarting(...)` the header is added at the last moment, so it is on error
responses too.

**Which Jakarta feature did the same job?** The `@Logged` interceptor from chapter 2
(`LoggedInterceptor.java`): code that runs around the real work without the service knowing.
The difference is the level. The interceptor wraps one method call, the middleware wraps the
whole HTTP request, so the closer match on the request level would be a servlet filter.

### Errors

`AddProblemDetails()` gives the problem+json body, and each exception has a small handler:

| Exception                 | Handler               | Status |
|---------------------------|-----------------------|--------|
| `LoanConflictException`   | `LoanConflictHandler` | 409    |
| `NotFoundException`       | `NotFoundHandler`     | 404    |
| `BadHttpRequestException` | `BadRequestHandler`   | 400    |

A handler returns `false` when the exception is not its own, and the next one is tried.
`UseStatusCodePages()` gives the same body to the errors that never reach my code (unknown path,
wrong method, wrong `Content-Type`, and the `Results.NotFound()` of the book endpoints).

## Part B notes

### Validation

`AddValidation()` plus attributes on the records. On a record the attribute needs
`[property: ...]`, otherwise it lands on the constructor parameter and is not seen.

`NewLoan` uses `long?` with `[Required]`. With a plain `long`, a body without `bookId` would
silently become `bookId = 0` and give a 404 instead of a 400.

### OpenAPI

`/openapi/v1.json` (Development only) is OpenAPI 3.1 and lists the five paths. The `Book` schema
has the same five fields as the Jakarta record. The difference I saw is `isbn`, which is typed
`["null", "string"]` because the C# property is `string?`.

### Tests

`dotnet.tests/LibraryApiTests.cs` has the same 8 scenarios as Lab 2, with
`WebApplicationFactory<Program>`: the real pipeline, no port and no container.

- xUnit: 8 passed (`docs/lab4-xunit-run.png`).
- Lab 2 JUnit suite on Jakarta, port 8080: 8 passed (`docs/lab4-junit-8080.png`).
- Lab 2 JUnit suite on .NET, port 8081: 8 passed (`docs/lab4-junit-8081.png`).

I did not change `LibraryApiTest.java`.

## Solo checkpoint A

The three lifetimes:

- **Singleton**: one instance for the whole application.
- **Scoped**: one instance per HTTP request.
- **Transient**: a new instance every time it is asked for.

The stores are singletons because they are the data of the application, and every request has
to see the same books. `LoanService` is scoped because it works for one request and keeps
nothing after it.

The rule in one sentence: a singleton must not depend on a scoped service.

The correlation id is the same idea as the `@Logged` interceptor of Lab 2: code that runs around
the real work and that the service does not know about.

## Solo checkpoint B

**What `[property: Required]` fixes.** On a positional record, a plain `[Required]` goes on the
constructor parameter. The validation reads the properties, so it would see nothing. `property:`
puts the attribute on the generated property.

**What `AddProblemDetails()` and `IExceptionHandler` replace.** The `ExceptionMapper` classes of
Lab 2 and the `ProblemDetail` record I wrote there to get the problem+json body.

**One thing the contract run proved that xUnit could not.** That the .NET service answers the
same JSON as the other implementation over real HTTP: same names, same status codes, same
problem fields. My xUnit tests only prove that the service agrees with itself.

## Contract differences found by the bridge

The first run of the JUnit suite against .NET was 7 of 8 (`docs/lab4-junit-first-run.txt`). The
other differences did not fail a test; I found them by sending the same requests to both ports
with curl and reading the answers side by side.

| # | What differed | Jakarta (8080) | .NET (8081), before | Decision |
|---|---------------|----------------|---------------------|----------|
| 1 | Validation `errors` | list of `{ field, message }`, `title: "Bad Request"` | object `{ "Title": ["..."] }`, `title: "One or more validation errors occurred."` | The contract was clear, .NET was wrong. Fixed in `Services/ValidationProblem.cs`. This is the test that failed. |
| 2 | Broken JSON or no body | 400 problem+json | 500 | .NET was wrong. Fixed with `Services/BadRequestHandler.cs` and `ThrowOnBadRequest`. |
| 3 | `X-Correlation-Id` on errors | (no such header) | missing when the error came from an exception | Bug in my middleware, fixed with `OnStarting`. Not in the contract. |
| 4 | `Location` | `http://localhost:8080/api/books/7` | `/api/books/7` | Both are valid HTTP. Contract made clear: absolute or relative. |
| 5 | Book without ISBN | no `isbn` field | `"isbn": null` | Contract made clear: both mean "no ISBN". |
| 6 | Dates | 6 digits after the seconds | 7 digits | Both ISO-8601 UTC. Contract made clear: the number of digits is not fixed. |
| 7 | `detail` on a 404 for a book | `"Book 999 does not exist"` | no `detail` | Contract made clear: `detail` is optional. |
| 8 | Extra problem members | none | `traceId` | RFC 9457 allows extra members. Contract says so now. |
| 9 | `Content-Type` | `application/json` | `application/json; charset=utf-8` | Contract made clear: compare the media type only. |

Things that were the same without any work: camelCase names, the `type` URLs and the `title` of
404, 409, 405 and 415, and `returnedAt: null` on an active loan.

The contract with these points is `docs/api-contract.md` (v1.1), exported again as
`docs/api-contract.pdf`.

## Mapping table, Jakarta to .NET

| Jakarta EE (file) | ASP.NET Core (file) |
|-------------------|---------------------|
| `@ApplicationScoped` on `InMemoryBookRepository.java` | `AddSingleton<IBookStore, InMemoryBookStore>()` in `Program.cs` |
| `@ApplicationScoped` on `LoanService.java` | `AddScoped<LoanService>()` in `Program.cs` |
| `@Inject` constructor + `protected` no-arg constructor in `LoanService.java` | primary constructor `LoanService(IBookStore books, ...)` in `Services/LoanService.cs` |
| `@ApplicationPath("/api")` in `RestApplication.java` + `@Path("/books")` in `BookResource.java` | `app.MapGroup("/api/books")` in `Endpoints/BookEndpoints.cs` |
| `@GET`, `@POST`, `@PUT`, `@DELETE` in `BookResource.java` | `MapGet`, `MapPost`, `MapPut`, `MapDelete` in `Endpoints/BookEndpoints.cs` |
| `@PathParam("id") long id` in `BookResource.java` | route `"/{id:long}"` and a `long id` parameter in `Endpoints/BookEndpoints.cs` |
| `@NotBlank @Size(max = 200)` in `NewBook.java` + `@Valid` in `BookResource.java` | `[property: Required, StringLength(200)]` in `Domain/NewBook.cs` + `AddValidation()` in `Program.cs` |
| `ValidationMapper.java` | `Services/ValidationProblem.cs` |
| `ConflictMapper.java` (`ExceptionMapper<ConflictException>`) | `Services/LoanConflictHandler.cs` (`IExceptionHandler`) + `AddProblemDetails()` |
| `NotFoundMapper.java` | `Services/NotFoundHandler.cs` |
| `MalformedJsonMapper.java` | `Services/BadRequestHandler.cs` |
| `WebApplicationMapper.java` (405, 415, unknown path) | `app.UseStatusCodePages()` in `Program.cs` |
| `@Logged` + `LoggedInterceptor.java` | correlation-id middleware (`app.Use(...)`) in `Program.cs` |
| `@Produces Clock` in `ClockProducer.java` | `AddSingleton(TimeProvider.System)` in `Program.cs` |
| `record Book(...)` in `Book.java` | `record Book(...)` in `Domain/Book.cs` |
| WildFly + `library.war` (`jakarta/Dockerfile`) | Kestrel inside the app (`dotnet/Dockerfile`) |

## Reflection

1. **What was shorter, what was longer, and why.** The whole .NET service is 23 files and about
   320 lines, the Jakarta one is 31 files and about 595 lines. Shorter: the endpoints, and the
   services, because a primary constructor replaces the `@Inject` constructor, the fields and the
   empty proxy constructor. Longer: `Program.cs`, because every service has to be registered by
   hand, and the validation errors, where I had to write code to get the shape of the contract.
2. **Which stack gave faster feedback.** .NET. The 8 xUnit tests run in about half a second with
   no server at all. The JUnit tests are as fast once they run, but they need the WAR built and
   WildFly started first.
3. **What the contract test showed that the unit tests did not.** My xUnit tests were written by
   me, for my service, so they agreed with whatever my service did. The JUnit suite was written
   for another implementation, and it is the one that caught the shape of the validation errors.
   The differences on `Location`, `isbn` and the dates only showed when I compared real HTTP
   answers from the two ports.
4. **Which validation error body is closer to RFC 9457 without changes.** .NET. It answers
   `application/problem+json` with `type`, `title`, `status` and `errors` with only
   `AddValidation()` and `AddProblemDetails()`. In Jakarta I wrote `ProblemDetail`, `Problems` and
   `ValidationMapper` to get the same thing. But the default .NET `errors` is an object and my
   contract says a list, so in the end it needed code too.
5. **The bridge.** I ran both from the terminal (Maven for the JUnit suite, `dotnet test` for
   xUnit), so I trusted the Maven output for the verdict: it is the one suite that does not know
   which implementation it is talking to.

## How it was run

There is no .NET SDK installed on my Mac, so I used the SDK image:

```bash
docker run --rm -v "$PWD":/src -w /src mcr.microsoft.com/dotnet/sdk:10.0 dotnet test dotnet.tests
```

For the bridge, the .NET service ran on 8081 with `dotnet run` in the same image, and the Lab 2
WAR ran on a local WildFly 41 on 8080. Then:

```bash
cd jakarta
mvn test -Dapi.base=http://localhost:8080
mvn test -Dapi.base=http://localhost:8081
```
