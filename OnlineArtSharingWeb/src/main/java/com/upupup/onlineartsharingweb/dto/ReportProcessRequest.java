package com.upupup.onlineartsharingweb.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReportProcessRequest {
    private Byte status;
    private Boolean rejectArtwork;
    private Boolean deleteComment;
    private Boolean banUser;
    private String reason;
    private String processRemark;
}
