package com.fintechnes.payment_engine.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fintechnes.payment_engine.entity.Contract;
import com.fintechnes.payment_engine.service.ContractService;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequiredArgsConstructor 
@RequestMapping("/api/contracts")
public class ContractController {

    private final ContractService contractService;

    @PostMapping
    public ResponseEntity<?> createContract(@RequestBody Map<String,Object> request) {
        String username = request.get("username").toString();
        String contractNumber = request.get("contractNumber").toString();
        BigDecimal principalAmount = new BigDecimal(request.get("principalAmount").toString());      
        int tenor = Integer.parseInt(request.get("tenor").toString());

        Contract created = contractService.createContractWithInstallment(username, contractNumber, principalAmount, tenor);
    
        return ResponseEntity.ok(Map.of(
            "message", "Contract created succesfully",
            "contractNumber", created.getContractNumber()
        ));
    }

    @GetMapping("/{contractNumber}")
    public ResponseEntity<?> getContract(@PathVariable String contractNumber,Authentication authentication) {
        String loggedInUsername = authentication.getName();
        String loggedInRole = authentication.getAuthorities().iterator().next().getAuthority();

        return ResponseEntity.ok(contractService.getContractDetail(contractNumber,loggedInUsername,loggedInRole));
    }
    
}
