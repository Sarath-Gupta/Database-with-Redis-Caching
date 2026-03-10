package com.database.optimization.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "partsupp")
@IdClass(PartSuppId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PartSupp {

    @Id
    private Long partKey;

    @Id
    private Long suppKey;

    private Integer availQty;

    private Double supplyCost;

    private String comment;
}
