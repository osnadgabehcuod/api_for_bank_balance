//this is to connect the Account class to the db to fascilitate data entry and retrieval
package com.example.demo.repository;

import com.example.demo.model.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long>{
    //spring will use this to perform most db commands on our behalf
    List<Account> findOwnerUsername(String ownerUsername);
    // lock a db row an active Transactional block commits
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.id = :id")
    Optional <Account> findIdWhileLocking(@Param("id") Long id);
}