package edu.campus.library.repository;

import edu.campus.library.domain.Loan;
import jakarta.data.repository.Find;
import jakarta.data.repository.Insert;
import jakarta.data.repository.Query;
import jakarta.data.repository.Repository;
import jakarta.data.repository.Update;

import java.util.Optional;

@Repository
public interface Loans {

    @Find
    Optional<Loan> findById(long id);

    @Query("select count(this) from Loan where memberId = :memberId and returnedAt is null")
    long countActiveByMember(long memberId);

    @Insert
    Loan insert(Loan loan);

    @Update
    Loan update(Loan loan);
}
