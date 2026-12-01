
package com.weddingphotofinder.auth.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AuthorizationTestController {

    @GetMapping("/admin/test")
    public String adminTest() {
        return "Admin authorization successful";
    }

    @GetMapping("/photographer/test")
    public String photographerTest() {
        return "Photographer authorization successful";
    }
}
