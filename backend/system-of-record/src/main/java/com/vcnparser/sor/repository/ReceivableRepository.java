package com.vcnparser.sor.repository;

import com.vcnparser.sor.entity.Receivable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReceivableRepository extends JpaRepository<Receivable, Long> {

    Optional<Receivable> findBySupplierNameAndAmountDueAndStatus(String supplierName, BigDecimal amountDue, String status);

    List<Receivable> findByStatus(String status);
}
