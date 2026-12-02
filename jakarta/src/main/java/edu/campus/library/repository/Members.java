package edu.campus.library.repository;

import edu.campus.library.domain.Member;
import jakarta.data.repository.Find;
import jakarta.data.repository.Insert;
import jakarta.data.repository.OrderBy;
import jakarta.data.repository.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface Members {

    @Find
    @OrderBy("id")
    List<Member> findAll();

    @Find
    Optional<Member> findById(long id);

    @Insert
    Member insert(Member member);
}
