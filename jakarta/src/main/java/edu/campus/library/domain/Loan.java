package edu.campus.library.domain;

import jakarta.json.bind.annotation.JsonbNillable;
import jakarta.json.bind.annotation.JsonbTransient;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.Instant;

// bookId and memberId stay plain columns (not @ManyToOne) so the JSON is exactly the Lab 2
// contract and a loan never drags its book or member along when it is serialized.
@Entity
@JsonbNillable
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private long bookId;

    @Column(nullable = false)
    private long memberId;

    @Column(nullable = false)
    private Instant loanedAt;

    private Instant returnedAt;

    // Login name of the caller who created the loan; used by the "only STAFF may return a loan
    // for someone else" rule. Not part of the JSON contract.
    private String borrowedBy;

    protected Loan() {
    }

    public Loan(long bookId, long memberId, Instant loanedAt, String borrowedBy) {
        this.bookId = bookId;
        this.memberId = memberId;
        this.loanedAt = loanedAt;
        this.borrowedBy = borrowedBy;
    }

    public boolean active() {
        return returnedAt == null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public long getBookId() {
        return bookId;
    }

    public void setBookId(long bookId) {
        this.bookId = bookId;
    }

    public long getMemberId() {
        return memberId;
    }

    public void setMemberId(long memberId) {
        this.memberId = memberId;
    }

    public Instant getLoanedAt() {
        return loanedAt;
    }

    public void setLoanedAt(Instant loanedAt) {
        this.loanedAt = loanedAt;
    }

    public Instant getReturnedAt() {
        return returnedAt;
    }

    public void setReturnedAt(Instant returnedAt) {
        this.returnedAt = returnedAt;
    }

    @JsonbTransient
    public String getBorrowedBy() {
        return borrowedBy;
    }

    public void setBorrowedBy(String borrowedBy) {
        this.borrowedBy = borrowedBy;
    }
}
