package com.chainbitx.api.model;

import lombok.Data;

import java.util.List;

/** 分页响应。 */
@Data
public class PageResult<T> {
    private List<T> records;
    private Long total;
    private Long size;
    private Long current;
    private Long pages;
}
