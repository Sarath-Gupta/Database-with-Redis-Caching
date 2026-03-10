package com.database.optimization.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Entity
@Table(name = "orders")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Orders {

    @Id
    private Long orderKey;

    private Long custKey;

    private String orderStatus;

    private Double totalPrice;

    private LocalDate orderDate;

    private String orderPriority;

    private String clerk;

    private Integer shipPriority;

    private String comment;
}
