package com.database.optimization.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PartSuppId implements Serializable {
    private Long partKey;
    private Long suppKey;
}
