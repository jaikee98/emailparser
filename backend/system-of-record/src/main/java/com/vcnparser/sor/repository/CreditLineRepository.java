package com.vcnparser.sor.repository;

import com.vcnparser.sor.entity.CreditLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CreditLineRepository extends JpaRepository<CreditLine, Long> {

    Optional<CreditLine> findByCustomerName(String customerName);
}
