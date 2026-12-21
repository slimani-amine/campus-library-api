namespace Library.Services;

public class NotFoundException(string message) : Exception(message);
