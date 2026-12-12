package com.example.mclaim.intf.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Callback payload (example fields). If PA and PB need very different payloads,
 * make one model per partner and send the callback from each partner's service instead.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CallbackReqBO {

    private String claimNo;
    private String status;
}
