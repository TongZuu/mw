package com.example.mclaim.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Stand-in for the existing claim request model. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimReqBO {

    private String policyNo;
}
