package com.goalguard.backend.base.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

public class BasePageRequest {

    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_PAGE = 1_000_000;

    @Getter
    @Setter
    @Min(0)
    @Max(MAX_PAGE)
    private Integer page;

    @Getter
    @Setter
    @Min(1)
    @Max(MAX_PAGE_SIZE)
    private Integer size;

    private final int defaultSize;

    public BasePageRequest() {
        this(DEFAULT_PAGE_SIZE);
    }

    protected BasePageRequest(int defaultSize) {
        this.defaultSize = defaultSize;
    }

    public int limit() {
        return size == null ? defaultSize : size;
    }

    public int offset() {
        return page == null ? 0 : page * limit();
    }
}
