package com.example.toolusage;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/users")
public class ProfileController {

    @GetMapping("/{id}/profile")
    public Map<String, Object> getProfile(
            @PathVariable int id) {

        Map<String, Object> profile = new HashMap<>();

        profile.put("userId", id);
        profile.put("name", "Rahul");
        profile.put("email", "rahul@gmail.com");
        profile.put("role", "Developer");

        return profile;
    }
}

