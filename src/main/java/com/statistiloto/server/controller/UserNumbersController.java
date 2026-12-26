package com.statistiloto.server.controller;

import com.statistiloto.server.domain.NumberCategory;
import com.statistiloto.server.dto.request.SaveNumbersRequest;
import com.statistiloto.server.dto.response.SavedNumbersResponse;
import com.statistiloto.server.service.SavedNumbersService;
import com.statistiloto.server.util.JwtUtils;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** CRUD for user-saved lottery numbers. Thin controllers — see {@code GlobalExceptionHandler}. */
@RestController
@RequestMapping("/api/user/numbers")
@Slf4j
public class UserNumbersController {

    private final SavedNumbersService savedNumbersService;

    public UserNumbersController(SavedNumbersService savedNumbersService) {
        this.savedNumbersService = savedNumbersService;
    }

    @GetMapping
    public List<SavedNumbersResponse> getMyNumbers(@AuthenticationPrincipal Jwt jwt) {
        String userSub = JwtUtils.requireUserSub(jwt);
        log.info("[getMyNumbers] START user={}", userSub);
        return savedNumbersService.getForUser(userSub);
    }

    /** The categories a set can be saved in, in display order. */
    @GetMapping("/categories")
    public NumberCategory[] getCategories() {
        return NumberCategory.values();
    }

    @PostMapping
    public SavedNumbersResponse saveNumbers(@AuthenticationPrincipal Jwt jwt,
                                            @Valid @RequestBody SaveNumbersRequest request) {
        String userSub = JwtUtils.requireUserSub(jwt);
        log.info("[saveNumbers] START user={} category={} count={} willBe={} dateFrom={} dateTo={}",
            userSub, request.category(), request.numbers().size(),
            request.willBe(), request.dateFrom(), request.dateTo());
        return savedNumbersService.save(userSub, request);
    }

    @DeleteMapping("/{id}")
    public void deleteNumbers(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        String userSub = JwtUtils.requireUserSub(jwt);
        log.info("[deleteNumbers] START user={} id={}", userSub, id);
        savedNumbersService.delete(userSub, id);
    }
}
