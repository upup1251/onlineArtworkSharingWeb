package com.upupup.onlineartsharingweb.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ArtworkResourceUploadResult {
    private String message;
    private String fileHash;
    private Integer duplicateCandidateCount;
    private List<ArtworkDuplicateCandidateDto> duplicateCandidates = new ArrayList<>();
}
