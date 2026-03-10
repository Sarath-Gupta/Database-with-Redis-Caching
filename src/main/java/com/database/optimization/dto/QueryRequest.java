package com.database.optimization.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryRequest {
    
    // We can also use bean validation here if spring-boot-starter-validation is added
    // @NotBlank(message = "Query name is required")
    private String queryName;
    
    // @NotNull(message = "Execution mode is required")
    private ExecutionMode mode;
}
