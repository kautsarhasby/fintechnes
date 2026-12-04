package com.fintechnes.payment_engine.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fintechnes.payment_engine.entity.Installment;

public interface InstallmentRepository extends JpaRepository<Installment, Long> {
    List<Installment> findByContractIdOrderByInstallmentNumberAsc(Long contractId);
    Optional<Installment> findFirstByContractIdAndStatusOrderByInstallmentNumberAsc(Long contractId, String status);
    Optional<Installment> findByContractContractNumberAndInstallmentNumber(String contractNumber, Integer installmentNumber);
}
