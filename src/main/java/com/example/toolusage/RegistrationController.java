package com.example.toolusage;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class RegistrationController {

    @PostMapping("/register")
    public String register(@RequestBody RegistrationRequest request) {

        if (request.getName() == null ||
                request.getEmail() == null) {

            return "Name and email are required!";
        }

        return "User registered successfully: "
                + request.getName();
    }
}

class RegistrationRequest {

    private String name;
    private String email;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
