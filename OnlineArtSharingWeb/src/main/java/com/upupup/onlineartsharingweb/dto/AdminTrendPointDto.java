package com.upupup.onlineartsharingweb.dto;

import lombok.Data;

@Data
public class AdminTrendPointDto {
    private String label;
    private long users;
    private long artworks;
    private long reports;
}
