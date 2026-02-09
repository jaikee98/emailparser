package com.vcnparser.sor.config;

import com.vcnparser.sor.entity.CreditLine;
import com.vcnparser.sor.entity.Receivable;
import com.vcnparser.sor.repository.CreditLineRepository;
import com.vcnparser.sor.repository.ReceivableRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final ReceivableRepository receivableRepository;
    private final CreditLineRepository creditLineRepository;

    public DataInitializer(ReceivableRepository receivableRepository, CreditLineRepository creditLineRepository) {
        this.receivableRepository = receivableRepository;
        this.creditLineRepository = creditLineRepository;
    }

    @Override
    public void run(String... args) {
        if (receivableRepository.count() == 0) {
            log.info("Seeding receivables demo data...");

            Receivable r1 = new Receivable();
            r1.setInvoiceId("INV-1001");
            r1.setCustomerName("TravelMania");
            r1.setSupplierName("ABZ Airways");
            r1.setAmountDue(new BigDecimal("5000.00"));
            r1.setStatus("OPEN");
            r1.setCreatedAt(Instant.now());
            receivableRepository.save(r1);

            Receivable r2 = new Receivable();
            r2.setInvoiceId("INV-1002");
            r2.setCustomerName("TravelMania");
            r2.setSupplierName("XYZ Hotels");
            r2.setAmountDue(new BigDecimal("2500.00"));
            r2.setStatus("OPEN");
            r2.setCreatedAt(Instant.now());
            receivableRepository.save(r2);

            log.info("Seeded {} receivables", receivableRepository.count());
        } else {
            log.info("Receivables table already populated, skipping seed");
        }

        if (creditLineRepository.count() == 0) {
            log.info("Seeding credit lines demo data...");

            CreditLine cl = new CreditLine();
            cl.setCustomerName("TravelMania");
            cl.setTotalCredit(new BigDecimal("100000.00"));
            cl.setAvailableCredit(new BigDecimal("75000.00"));
            cl.setUpdatedAt(Instant.now());
            creditLineRepository.save(cl);

            log.info("Seeded {} credit lines", creditLineRepository.count());
        } else {
            log.info("Credit lines table already populated, skipping seed");
        }
    }
}
