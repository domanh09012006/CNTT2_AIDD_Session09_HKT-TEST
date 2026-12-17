package com.pawcare.service;

import com.pawcare.entity.KennelType;
import java.time.LocalDate;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Serializes capacity-checking writes per (checkInDate, kennelType) slot across concurrent requests.
 */
@Component
public class CapacityLockManager {
  private final ConcurrentHashMap<String, ReentrantLock> slotLocks = new ConcurrentHashMap<>();

  public <T> T executeWithSlotLock(LocalDate date, KennelType kennelType, Supplier<T> action) {
    String key = date + ":" + kennelType.name();
    ReentrantLock lock = slotLocks.computeIfAbsent(key, ignored -> new ReentrantLock());
    lock.lock();
    try {
      return action.get();
    } finally {
      lock.unlock();
    }
  }
}
