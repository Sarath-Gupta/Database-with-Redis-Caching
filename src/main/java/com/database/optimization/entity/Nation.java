package com.database.optimization.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "nation")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Nation {

    @Id
    private Long nationKey;

    private String name;

    private Long regionKey;

    private String comment;
}
