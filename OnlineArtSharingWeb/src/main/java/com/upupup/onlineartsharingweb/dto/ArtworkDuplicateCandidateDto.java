package com.upupup.onlineartsharingweb.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ArtworkDuplicateCandidateDto {
    private Long artworkId;
    private String artworkTitle;
    private Long authorId;
    private String authorName;
    private Long coverResourceId;
    private Byte artworkType;
    private Integer matchedHashCount;
}
