using Library.Domain;

namespace Library.Services;

public interface IMemberStore
{
    IReadOnlyList<Member> All();
    Member? Find(long id);
    Member Add(NewMember request);
}
