package com.stockwise.repository;

import com.stockwise.model.Inventory;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository {
    Inventory save(Inventory item);
    Optional<Inventory> findById(String itemId);
    List<Inventory> findAll();
    List<Inventory> findByNameContaining(String name);
    List<Inventory> findByCategory(String category);
    boolean deleteById(String itemId);
    boolean existsById(String itemId);
    int count();
}
