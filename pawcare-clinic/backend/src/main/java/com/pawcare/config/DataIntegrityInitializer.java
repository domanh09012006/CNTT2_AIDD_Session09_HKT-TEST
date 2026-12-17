package com.pawcare.config;

import com.pawcare.service.StayTransactionService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Ensures pre-seeded COMPLETED stays have a populated final_amount on startup.
 */
@Component
public class DataIntegrityInitializer implements ApplicationRunner {
  private final ObjectProvider<StayTransactionService> transactionServiceProvider;

  public DataIntegrityInitializer(
      ObjectProvider<StayTransactionService> transactionServiceProvider) {
    this.transactionServiceProvider = transactionServiceProvider;
  }

  @Override
  public void run(ApplicationArguments args) {
    StayTransactionService transactionService = transactionServiceProvider.getIfAvailable();
    if (transactionService != null) {
      transactionService.backfillCompletedFinalAmount();
    }
  }
}
