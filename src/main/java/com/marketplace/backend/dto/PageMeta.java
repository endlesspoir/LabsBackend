package com.marketplace.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class PageMeta {

    private Long totalItems;
    private Integer totalPages;
    private Integer currentPage;
    private Integer limit;
}
