package com.moit.server.capsule;

import com.moit.server.capsule.dto.CreateCapsuleRequest;
import com.moit.server.capsule.dto.CreateCapsuleResponse;
import com.moit.server.common.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/capsules")
@RequiredArgsConstructor
public class CapsuleController {

    private final CapsuleCommandService commandService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateCapsuleResponse create(@LoginUser Long me, @Valid @RequestBody CreateCapsuleRequest req) {
        return commandService.create(me, req);
    }
}
