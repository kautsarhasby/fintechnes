package com.fintechnes.payment_engine.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.fintechnes.payment_engine.entity.Contract;

import jakarta.persistence.LockModeType;


public interface ContractRepository extends JpaRepository<Contract, Long> {
    Optional<Contract> findByContractNumber(String contractNumber);

    @Lock (LockModeType.PESSIMISTIC_WRITE)
    @Query ("SELECT c FROM Contract c WHERE c.contractNumber = :contractNumber")
    Optional<Contract> findByContractNumberForUpdate(String contractNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query ("SELECT c FROM Contract c WHERE c.id = :id")
    Optional<Contract> findByIdWithLock(@Param("id") Long Id);
}
