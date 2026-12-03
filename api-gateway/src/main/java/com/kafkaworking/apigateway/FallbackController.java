package com.kafkaworking.apigateway;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Answer when the backend is down, too slow, or the circuit is open. */
@RestController
public class FallbackController {

    @RequestMapping("/fallback")
    public ProblemDetail fallback() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "The shop is temporarily unavailable. Check whether your request went through, then retry.");
    }
}
