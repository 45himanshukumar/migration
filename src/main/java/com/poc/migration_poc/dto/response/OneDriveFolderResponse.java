package com.poc.migration_poc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor

public class OneDriveFolderResponse {
    private String                    folderPath;
    private int                       totalItems;
    private List<OneDriveItemResponse> items;

}
