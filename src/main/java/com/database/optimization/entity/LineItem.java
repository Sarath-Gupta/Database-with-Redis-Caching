package com.database.optimization.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Entity
@Table(name = "lineitem")
@IdClass(LineItemId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LineItem {

    @Id
    private Long orderKey;

    @Id
    private Integer lineNumber;

    private Long partKey;

    private Long suppKey;

    private Integer quantity;

    private Double extendedPrice;

    private Double discount;

    private Double tax;

    private String returnFlag;

    private String lineStatus;

    private LocalDate shipDate;

    private LocalDate commitDate;

    private LocalDate receiptDate;

    private String shipInstruct;

    private String shipMode;

    private String comment;
}
