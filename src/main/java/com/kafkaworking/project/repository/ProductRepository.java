package com.kafkaworking.project.repository;

import java.math.BigDecimal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kafkaworking.project.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /** Checks and deducts in one statement, so concurrent consumers cannot oversell. Returns 0 if not enough stock. */
    @Modifying
    @Query("update Product p set p.stockCount = p.stockCount - :quantity "
            + "where p.id = :id and p.stockCount >= :quantity")
    int deductStock(@Param("id") Long id, @Param("quantity") int quantity);

    /** Leaves stockCount alone, so editing cannot undo a reservation made at the same moment. */
    @Modifying
    @Query("update Product p set p.name = :name, p.description = :description, p.price = :price, "
            + "p.salePrice = :salePrice where p.id = :id")
    int updateDetails(@Param("id") Long id, @Param("name") String name, @Param("description") String description,
            @Param("price") BigDecimal price, @Param("salePrice") BigDecimal salePrice);

    @Modifying
    @Query("update Product p set p.stockCount = p.stockCount + :quantity where p.id = :id")
    int restoreStock(@Param("id") Long id, @Param("quantity") int quantity);
}
