package com.vulnfollowup.dto;

import java.util.List;

/** Página de activos (schema AssetPage del contrato: PageInfo + content). */
public class AssetPage {

    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private List<AssetResponse> content;

    public AssetPage(int page, int size, long totalElements, int totalPages, List<AssetResponse> content) {
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
        this.content = content;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public List<AssetResponse> getContent() {
        return content;
    }
}
