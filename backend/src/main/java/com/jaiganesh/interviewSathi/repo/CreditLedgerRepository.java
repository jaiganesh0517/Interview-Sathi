package com.jaiganesh.interviewSathi.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jaiganesh.interviewSathi.model.CreditLedger;

public interface CreditLedgerRepository extends JpaRepository<CreditLedger, Long>{

	List<CreditLedger> findTop50ByUser_UserIdOrderByCreatedAtDesc(Long userId);
}
