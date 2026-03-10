package com.database.optimization.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "part")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Part {

    @Id
    private Long partKey;

    private String name;

    private String mfgr;

    private String brand;

    private String type;

    private Integer size;

    private String container;

    private Double retailPrice;

    private String comment;
}
