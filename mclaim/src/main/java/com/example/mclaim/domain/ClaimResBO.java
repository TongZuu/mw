package com.example.mclaim.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Stand-in for the existing claim response model. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimResBO {

    private String claimNo;
    private String status;
}
