package com.goalguard.backend.base.response;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BasePageResponse<T> {
    private final List<T> items;
    private final long total;
}
