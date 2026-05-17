package com.explorenext.social.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class CursorPageResponse<T> {
    private List<T> content;
    private String nextCursor;
    private boolean hasMore;
    private int size;
}
