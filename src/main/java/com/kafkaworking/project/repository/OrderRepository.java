package com.kafkaworking.project.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kafkaworking.project.entity.OrderStatus;
import com.kafkaworking.project.entity.ProductOrder;

public interface OrderRepository extends JpaRepository<ProductOrder, Long> {

    List<ProductOrder> findTop50ByOrderByIdDesc();

    List<ProductOrder> findTop50ByUserIdOrderByIdDesc(Long userId);

    /** Check and change in one statement, so two listeners cannot overwrite each other. */
    @Modifying
    @Query("update ProductOrder o set o.status = :to where o.id = :id and o.status in :from")
    int changeStatus(@Param("id") Long id, @Param("to") OrderStatus to,
            @Param("from") Collection<OrderStatus> from);
}
