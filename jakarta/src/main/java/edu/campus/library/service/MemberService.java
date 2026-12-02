package edu.campus.library.service;

import edu.campus.library.domain.Member;
import edu.campus.library.domain.NewMember;
import edu.campus.library.repository.Members;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

// Request-scoped: the generated Jakarta Data repositories (Books_, Members_, Loans_) are @Dependent
// and each holds one Hibernate StatelessSession, which is not thread-safe. A request-scoped service
// gets its own repository instances, so a session is never shared by two requests at once.
@RequestScoped
@Logged
@Transactional
public class MemberService {

    private Members members;

    protected MemberService() {
    }

    @Inject
    public MemberService(Members members) {
        this.members = members;
    }

    public List<Member> findAll() {
        return members.findAll();
    }

    public Member create(NewMember newMember) {
        return members.insert(new Member(newMember.name(), newMember.email()));
    }
}
