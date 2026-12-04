package com.fintechnes.payment_engine.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fintechnes.payment_engine.entity.Contract;
import com.fintechnes.payment_engine.entity.ContractStatus;
import com.fintechnes.payment_engine.entity.Installment;
import com.fintechnes.payment_engine.entity.InstallmentStatus;
import com.fintechnes.payment_engine.entity.User;
import com.fintechnes.payment_engine.repository.ContractRepository;
import com.fintechnes.payment_engine.repository.InstallmentRepository;
import com.fintechnes.payment_engine.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@RequiredArgsConstructor    
@Slf4j 
public class ContractService {
    
    private final ContractRepository contractRepository;
    private final InstallmentRepository installmentRepository;
    private final UserRepository userRepository;

    @Transactional
    public Contract createContractWithInstallment(String username, String contractNumber, BigDecimal totalPrincipal, int tenorMonths){
        User client = userRepository.findByUsername(username)
                        .orElseThrow(()-> new RuntimeException("Client not found : " +  username));
        
        Contract contract = Contract.builder()
                            .contractNumber(contractNumber)
                            .user(client)
                            .principalAmount(totalPrincipal)
                            .remainingBalance(totalPrincipal)
                            .tenor(tenorMonths)
                            .status(ContractStatus.ACTIVE)
                            .build();

        Contract savedContract = contractRepository.save(contract);

        BigDecimal monthlyAmount = totalPrincipal.divide(BigDecimal.valueOf(tenorMonths),2, RoundingMode.HALF_UP);

        List<Installment> installments = new ArrayList<>();
        for (int i = 1; i <= tenorMonths;i++){
            installments.add(Installment.builder()
                            .contract(savedContract)
                            .installmentNumber(i)
                            .nominal(monthlyAmount)
                            .dueDate(LocalDate.now().plusMonths(i))
                            .status(InstallmentStatus.UNPAID)
                            .build());
        }

        installmentRepository.saveAll(installments);
        log.info("Contract {} for {} Successfully created with {} tenor months",contractNumber,username,tenorMonths);

        return savedContract;
    }

    @Cacheable(value = "contract_details", key = "#contractNumber")
    public Map<String, Object> getContractDetail(String contractNumber, String loggedInUsername, String loggedInRole) {
        Contract contract = contractRepository.findByContractNumber(contractNumber)
                            .orElseThrow(()-> new RuntimeException("Contract Number not found"));

        if (!"ADMIN_FINANCE".equals(loggedInRole) && !contract.getUser().getUsername().equals(loggedInUsername)){
            log.warn("IDOR Attempt detected, username with {} trying to get contract's {} detail", loggedInUsername, contract.getUser().getUsername());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: you don't have permission to access the contract");
        }

        var installments = installmentRepository
                            .findByContractIdOrderByInstallmentNumberAsc(contract.getId())
                            .stream()
                            .map(inst -> Map.<String, Object>of(
                                "installmentNumber", inst.getInstallmentNumber(),
                                "nominal", inst.getNominal(),
                                "dueDate", inst.getDueDate().toString(),
                                "status", inst.getStatus().name()
                            ))
                            .toList();

        return Map.of(
            "contractNumber", contract.getContractNumber(),
            "owner", contract.getUser().getUsername(),
            "tenor", contract.getTenor(),
            "principalAmount", contract.getPrincipalAmount(),
            "remainingBalance", contract.getRemainingBalance(),
            "status", contract.getStatus(),
            "installments", installments
        );
        
    }
}
